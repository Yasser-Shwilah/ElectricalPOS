using ElectricalPOS.Models;
using Microsoft.EntityFrameworkCore;

namespace ElectricalPOS.Services
{
    public sealed class CustomerPaymentService
    {
        private readonly ICurrencyService _currencyService = new CurrencyService();

        public async Task<List<CustomerPayment>> GetPaymentsAsync(int saleId)
        {
            using var context = new ElectricalPOSContext();
            return await context.CustomerPayments
                .Include(p => p.Accountant)
                .Where(p => p.SaleId == saleId)
                .OrderBy(p => p.PaymentDate)
                .ToListAsync();
        }

        public async Task<(bool Success, string Message, CustomerPayment? Payment)> AddPaymentAsync(
            int saleId,
            User accountant,
            decimal originalAmount,
            CurrencyCode paymentCurrency,
            string? paymentMethod = null)
        {
            if (originalAmount <= 0)
                return (false, "مبلغ الدفع يجب أن يكون أكبر من صفر.", null);

            using var context = new ElectricalPOSContext();
            await using var transaction = await context.Database.BeginTransactionAsync();

            var sale = await context.Sales.FirstOrDefaultAsync(s => s.Id == saleId);
            if (sale == null)
                return (false, "الفاتورة غير موجودة.", null);

            var activeRate = await context.ExchangeRates
                .Where(r => r.IsActive)
                .OrderByDescending(r => r.EffectiveAt)
                .FirstOrDefaultAsync();
            if (activeRate == null)
                return (false, "يجب تحديد سعر صرف نشط قبل استلام الدفعات.", null);

            var amountInUsd = paymentCurrency == CurrencyCode.USD
                ? decimal.Round(originalAmount, 2, MidpointRounding.AwayFromZero)
                : _currencyService.ConvertSypToUsd(originalAmount, activeRate.USDToSYP);

            var paidUsd = await context.CustomerPayments
                .Where(p => p.SaleId == saleId)
                .SumAsync(p => (decimal?)p.AmountInUSD) ?? 0m;

            var remaining = decimal.Round(sale.TotalAmount - paidUsd, 2, MidpointRounding.AwayFromZero);
            if (amountInUsd > remaining)
                return (false, $"مبلغ الدفع يتجاوز الرصيد المتبقي: {remaining:N2} USD.", null);

            var payment = new CustomerPayment
            {
                SaleId = saleId,
                OriginalAmount = decimal.Round(originalAmount, 2, MidpointRounding.AwayFromZero),
                PaymentCurrency = paymentCurrency.ToString(),
                ExchangeRateAtPayment = activeRate.USDToSYP,
                AmountInUSD = amountInUsd,
                PaymentDate = DateTime.Now,
                AccountantId = accountant.Id,
                PaymentMethod = paymentMethod
            };

            context.CustomerPayments.Add(payment);
            await context.SaveChangesAsync();
            await transaction.CommitAsync();
            return (true, "تم تسجيل الدفع بنجاح.", payment);
        }

        public async Task<decimal> GetRemainingUsdAsync(int saleId)
        {
            using var context = new ElectricalPOSContext();
            var sale = await context.Sales.AsNoTracking().FirstOrDefaultAsync(s => s.Id == saleId);
            if (sale == null) return 0m;
            var paid = await context.CustomerPayments
                .Where(p => p.SaleId == saleId)
                .SumAsync(p => (decimal?)p.AmountInUSD) ?? 0m;
            return decimal.Round(sale.TotalAmount - paid, 2, MidpointRounding.AwayFromZero);
        }
    }
}
