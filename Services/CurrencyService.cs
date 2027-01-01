using System.Globalization;

namespace ElectricalPOS.Services
{
    public interface ICurrencyService
    {
        CurrencyConversionResult Convert(decimal amount, CurrencyCode from, CurrencyCode to, decimal usdToSypRate);
        decimal ConvertUsdToSyp(decimal usdAmount, decimal usdToSypRate);
        decimal ConvertSypToUsd(decimal sypAmount, decimal usdToSypRate);
        string Format(decimal amount, CurrencyCode currency);
    }

    public sealed class CurrencyService : ICurrencyService
    {
        private const decimal SypPrecision = 0.01m;

        public CurrencyConversionResult Convert(decimal amount, CurrencyCode from, CurrencyCode to, decimal usdToSypRate)
        {
            if (amount < 0)
                throw new ArgumentOutOfRangeException(nameof(amount), "المبلغ لا يمكن أن يكون سالباً.");
            if (usdToSypRate <= 0)
                throw new ArgumentOutOfRangeException(nameof(usdToSypRate), "سعر الصرف يجب أن يكون أكبر من صفر.");

            var converted = from switch
            {
                CurrencyCode.USD when to == CurrencyCode.SYP => ConvertUsdToSyp(amount, usdToSypRate),
                CurrencyCode.SYP when to == CurrencyCode.USD => ConvertSypToUsd(amount, usdToSypRate),
                _ when from == to => Round(amount, from),
                _ => throw new ArgumentException("تحويل عملة غير صالح.")
            };

            return new CurrencyConversionResult(amount, from, converted, to, usdToSypRate, converted);
        }

        public decimal ConvertUsdToSyp(decimal usdAmount, decimal usdToSypRate)
        {
            if (usdAmount < 0) throw new ArgumentOutOfRangeException(nameof(usdAmount));
            ValidateRate(usdToSypRate);
            return Round(usdAmount * usdToSypRate, CurrencyCode.SYP);
        }

        public decimal ConvertSypToUsd(decimal sypAmount, decimal usdToSypRate)
        {
            if (sypAmount < 0) throw new ArgumentOutOfRangeException(nameof(sypAmount));
            ValidateRate(usdToSypRate);
            return Round(sypAmount / usdToSypRate, CurrencyCode.USD);
        }

        public string Format(decimal amount, CurrencyCode currency)
        {
            var rounded = Round(amount, currency);
            return currency == CurrencyCode.USD
                ? string.Format(CultureInfo.GetCultureInfo("en-US"), "{0:C2}", rounded)
                : string.Format(CultureInfo.GetCultureInfo("en-US"), "{0:N2} ل.س", rounded);
        }

        private static decimal Round(decimal amount, CurrencyCode currency)
        {
            var precision = currency == CurrencyCode.USD ? 2 : 2;
            return decimal.Round(amount, precision, MidpointRounding.AwayFromZero);
        }

        private static void ValidateRate(decimal rate)
        {
            if (rate <= 0) throw new ArgumentOutOfRangeException(nameof(rate), "سعر الصرف يجب أن يكون أكبر من صفر.");
        }
    }
}
