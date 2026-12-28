using ElectricalPOS.Api.Data;
using ElectricalPOS.Api.Dtos;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Api.Controllers;

[ApiController]
[Route("api")]
[Authorize]
public sealed class CatalogController(PosDbContext db) : ControllerBase
{
    [HttpGet("categories")]
    public async Task<ActionResult<List<CategoryDto>>> GetCategories()
    {
        var items = await db.Categories.AsNoTracking()
            .Select(c => new CategoryDto(c.Id, c.Name, c.Products.Count))
            .OrderBy(c => c.Name)
            .ToListAsync();
        return Ok(items);
    }

    [HttpPost("categories")]
    [Authorize(Roles = "Admin")]
    public async Task<ActionResult<CategoryDto>> CreateCategory([FromBody] UpsertCategoryRequest request)
    {
        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم التصنيف مطلوب" });

        var exists = await db.Categories.AnyAsync(c => c.Name == name);
        if (exists)
            return Conflict(new { message = "هذا التصنيف موجود مسبقاً" });

        var entity = new CategoryEntity { Name = name };
        db.Categories.Add(entity);
        await db.SaveChangesAsync();
        return Ok(new CategoryDto(entity.Id, entity.Name, 0));
    }

    [HttpPut("categories/{id:int}")]
    [Authorize(Roles = "Admin")]
    public async Task<ActionResult<CategoryDto>> UpdateCategory(int id, [FromBody] UpsertCategoryRequest request)
    {
        var entity = await db.Categories.Include(c => c.Products).FirstOrDefaultAsync(c => c.Id == id);
        if (entity == null)
            return NotFound(new { message = "التصنيف غير موجود" });

        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم التصنيف مطلوب" });

        var exists = await db.Categories.AnyAsync(c => c.Id != id && c.Name == name);
        if (exists)
            return Conflict(new { message = "يوجد تصنيف آخر بنفس الاسم" });

        entity.Name = name;
        await db.SaveChangesAsync();
        return Ok(new CategoryDto(entity.Id, entity.Name, entity.Products.Count));
    }

    [HttpDelete("categories/{id:int}")]
    [Authorize(Roles = "Admin")]
    public async Task<IActionResult> DeleteCategory(int id)
    {
        var entity = await db.Categories.Include(c => c.Products).FirstOrDefaultAsync(c => c.Id == id);
        if (entity == null)
            return NotFound(new { message = "التصنيف غير موجود" });

        if (entity.Products.Count > 0)
            return BadRequest(new { message = $"لا يمكن حذف التصنيف لأنه مرتبط بـ {entity.Products.Count} منتج" });

        db.Categories.Remove(entity);
        await db.SaveChangesAsync();
        return NoContent();
    }

    [HttpGet("products")]
    public async Task<ActionResult<List<ProductDto>>> GetProducts(
        [FromQuery] string? search = null,
        [FromQuery] int? categoryId = null,
        [FromQuery] bool lowStockOnly = false)
    {
        var query = db.Products.AsNoTracking().Include(p => p.Category).AsQueryable();

        if (!string.IsNullOrWhiteSpace(search))
        {
            var term = search.Trim();
            query = query.Where(p =>
                p.Name.Contains(term) ||
                (p.ModelNumber != null && p.ModelNumber.Contains(term)));
        }

        if (categoryId.HasValue && categoryId.Value > 0)
            query = query.Where(p => p.CategoryId == categoryId.Value);

        if (lowStockOnly)
            query = query.Where(p => p.Quantity <= 5);

        var items = await query
            .OrderBy(p => p.Name)
            .Select(p => new ProductDto(
                p.Id, p.Name, p.CategoryId, p.Category.Name,
                p.PurchasePrice, p.SalePrice, p.ModelNumber, p.Quantity, p.LastSaleDate))
            .ToListAsync();

        return Ok(items);
    }

    [HttpGet("products/lookup")]
    public async Task<ActionResult<ProductDto>> LookupByCode([FromQuery] string code)
    {
        if (string.IsNullOrWhiteSpace(code))
            return BadRequest(new { message = "يرجى تمرير رمز البحث" });

        var term = code.Trim();
        var product = await db.Products.AsNoTracking()
            .Include(p => p.Category)
            .FirstOrDefaultAsync(p => p.ModelNumber == term || p.Id.ToString() == term || p.Name == term);

        if (product == null)
            return NotFound(new { message = "لم يتم العثور على المنتج" });

        return Ok(ToDto(product));
    }

    [HttpPost("products")]
    [Authorize(Roles = "Admin")]
    public async Task<ActionResult<ProductDto>> CreateProduct([FromBody] UpsertProductRequest request)
    {
        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم المنتج مطلوب" });
        if (request.PurchasePrice < 0 || request.SalePrice <= 0)
            return BadRequest(new { message = "تحقق من سعر الشراء وسعر البيع" });
        if (request.Quantity < 0)
            return BadRequest(new { message = "الكمية لا يمكن أن تكون سالبة" });

        var cat = await db.Categories.FirstOrDefaultAsync(c => c.Id == request.CategoryId);
        if (cat == null)
            return BadRequest(new { message = "التصنيف المختار غير موجود" });

        var product = new ProductEntity
        {
            Name = name,
            CategoryId = cat.Id,
            PurchasePrice = decimal.Round(request.PurchasePrice, 2),
            SalePrice = decimal.Round(request.SalePrice, 2),
            ModelNumber = string.IsNullOrWhiteSpace(request.ModelNumber) ? null : request.ModelNumber.Trim(),
            Quantity = request.Quantity,
            CreatedAt = DateTime.Now
        };

        db.Products.Add(product);
        await db.SaveChangesAsync();

        if (product.Quantity > 0)
        {
            db.StockMovements.Add(new StockMovementEntity
            {
                ProductId = product.Id,
                MovementType = "Initial",
                Quantity = product.Quantity,
                Date = DateTime.Now,
                RelatedDocument = "إضافة منتج جديد"
            });
            await db.SaveChangesAsync();
        }

        product.Category = cat;
        return Ok(ToDto(product));
    }

    [HttpPut("products/{id:int}")]
    [Authorize(Roles = "Admin")]
    public async Task<ActionResult<ProductDto>> UpdateProduct(int id, [FromBody] UpsertProductRequest request)
    {
        var product = await db.Products.Include(p => p.Category).FirstOrDefaultAsync(p => p.Id == id);
        if (product == null)
            return NotFound(new { message = "المنتج غير موجود" });

        var name = request.Name?.Trim() ?? string.Empty;
        if (string.IsNullOrWhiteSpace(name))
            return BadRequest(new { message = "اسم المنتج مطلوب" });
        if (request.PurchasePrice < 0 || request.SalePrice <= 0)
            return BadRequest(new { message = "تحقق من سعر الشراء وسعر البيع" });
        if (request.Quantity < 0)
            return BadRequest(new { message = "الكمية لا يمكن أن تكون سالبة" });

        var cat = await db.Categories.FirstOrDefaultAsync(c => c.Id == request.CategoryId);
        if (cat == null)
            return BadRequest(new { message = "التصنيف المختار غير موجود" });

        var delta = request.Quantity - product.Quantity;
        product.Name = name;
        product.CategoryId = cat.Id;
        product.Category = cat;
        product.PurchasePrice = decimal.Round(request.PurchasePrice, 2);
        product.SalePrice = decimal.Round(request.SalePrice, 2);
        product.ModelNumber = string.IsNullOrWhiteSpace(request.ModelNumber) ? null : request.ModelNumber.Trim();
        product.Quantity = request.Quantity;

        if (delta != 0)
        {
            db.StockMovements.Add(new StockMovementEntity
            {
                ProductId = product.Id,
                MovementType = "Adjustment",
                Quantity = delta,
                Date = DateTime.Now,
                RelatedDocument = "تعديل بيانات المنتج"
            });
        }

        await db.SaveChangesAsync();
        return Ok(ToDto(product));
    }

    [HttpDelete("products/{id:int}")]
    [Authorize(Roles = "Admin")]
    public async Task<IActionResult> DeleteProduct(int id)
    {
        var product = await db.Products.FirstOrDefaultAsync(p => p.Id == id);
        if (product == null)
            return NotFound(new { message = "المنتج غير موجود" });

        var usedInSales = await db.SaleItems.AnyAsync(si => si.ProductId == id);
        var usedInPurchases = await db.PurchaseItems.AnyAsync(pi => pi.ProductId == id);
        if (usedInSales || usedInPurchases)
            return BadRequest(new { message = "لا يمكن حذف المنتج لأنه مرتبط بفواتير مبيعات أو مشتريات" });

        var movements = await db.StockMovements.Where(m => m.ProductId == id).ToListAsync();
        if (movements.Count > 0)
            db.StockMovements.RemoveRange(movements);

        db.Products.Remove(product);
        await db.SaveChangesAsync();
        return NoContent();
    }

    [HttpPost("inventory/adjust")]
    [Authorize(Roles = "Admin")]
    public async Task<ActionResult<ProductDto>> AdjustStock([FromBody] AdjustStockRequest request)
    {
        var product = await db.Products.Include(p => p.Category)
            .FirstOrDefaultAsync(p => p.Id == request.ProductId);

        if (product == null)
            return NotFound(new { message = "المنتج غير موجود" });
        if (request.NewQuantity < 0)
            return BadRequest(new { message = "الكمية لا يمكن أن تكون سالبة" });

        var delta = request.NewQuantity - product.Quantity;
        product.Quantity = request.NewQuantity;

        db.StockMovements.Add(new StockMovementEntity
        {
            ProductId = product.Id,
            MovementType = "Adjustment",
            Quantity = delta,
            Date = DateTime.Now,
            RelatedDocument = string.IsNullOrWhiteSpace(request.Reason) ? "جرد عبر تطبيق الأندرويد" : request.Reason.Trim()
        });

        await db.SaveChangesAsync();
        return Ok(ToDto(product));
    }

    [HttpGet("inventory/movements")]
    public async Task<ActionResult<List<StockMovementDto>>> GetStockMovements(
        [FromQuery] int? productId = null,
        [FromQuery] int take = 100)
    {
        var count = Math.Clamp(take, 1, 300);
        var query = from m in db.StockMovements.AsNoTracking()
                    join p in db.Products.AsNoTracking() on m.ProductId equals p.Id into pj
                    from prod in pj.DefaultIfEmpty()
                    where !productId.HasValue || m.ProductId == productId.Value
                    orderby m.Date descending
                    select new StockMovementDto(
                        m.Id,
                        m.ProductId,
                        prod != null ? prod.Name : $"منتج #{m.ProductId}",
                        m.MovementType,
                        m.Quantity,
                        m.Date,
                        m.RelatedDocument);

        return Ok(await query.Take(count).ToListAsync());
    }

    private static ProductDto ToDto(ProductEntity p) => new(
        p.Id, p.Name, p.CategoryId, p.Category.Name,
        p.PurchasePrice, p.SalePrice, p.ModelNumber, p.Quantity, p.LastSaleDate);
}
