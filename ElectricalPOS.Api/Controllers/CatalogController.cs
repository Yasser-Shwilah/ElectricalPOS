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

        return Ok(new ProductDto(
            product.Id, product.Name, product.CategoryId, product.Category.Name,
            product.PurchasePrice, product.SalePrice, product.ModelNumber, product.Quantity, product.LastSaleDate));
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
            RelatedDocument = string.IsNullOrWhiteSpace(request.Reason) ? "Mobile Stock Audit" : request.Reason.Trim()
        });

        await db.SaveChangesAsync();
        return Ok(new ProductDto(
            product.Id, product.Name, product.CategoryId, product.Category.Name,
            product.PurchasePrice, product.SalePrice, product.ModelNumber, product.Quantity, product.LastSaleDate));
    }
}
