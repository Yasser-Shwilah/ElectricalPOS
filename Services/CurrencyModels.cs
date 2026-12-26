namespace ElectricalPOS.Services
{
    public enum CurrencyCode
    {
        USD,
        SYP
    }

    public sealed record CurrencyConversionResult(
        decimal SourceAmount,
        CurrencyCode SourceCurrency,
        decimal ConvertedAmount,
        CurrencyCode TargetCurrency,
        decimal ExchangeRate,
        decimal RoundedAmount);
}
