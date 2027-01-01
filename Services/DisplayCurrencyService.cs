namespace ElectricalPOS.Services
{
    public sealed class DisplayCurrencyService
    {
        private readonly ExchangeRateService _exchangeRateService = new();

        public async Task<decimal?> GetActiveRateAsync()
        {
            var rate = await _exchangeRateService.GetActiveRateAsync();
            return rate?.USDToSYP;
        }

        public string FormatUsd(decimal usdAmount, string currency, decimal? usdToSypRate)
        {
            var isSyp = string.Equals(currency, "SYP", StringComparison.OrdinalIgnoreCase);
            if (!isSyp)
                return new CurrencyService().Format(usdAmount, CurrencyCode.USD);

            if (!usdToSypRate.HasValue || usdToSypRate.Value <= 0)
                return "غير متاح";

            var sypAmount = new CurrencyService().ConvertUsdToSyp(usdAmount, usdToSypRate.Value);
            return new CurrencyService().Format(sypAmount, CurrencyCode.SYP);
        }
    }
}
