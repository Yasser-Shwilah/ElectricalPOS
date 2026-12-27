import 'package:intl/intl.dart' hide TextDirection;

/// Consistent financial & dual-currency formatters across every screen.
abstract final class PosFormatters {
  static final NumberFormat _usdWhole = NumberFormat('#,##0', 'en_US');
  static final NumberFormat _usdExact = NumberFormat('#,##0.00', 'en_US');
  static final NumberFormat _sypFmt = NumberFormat('#,##0', 'en_US');
  static final DateFormat _dateTime = DateFormat('yyyy/MM/dd  HH:mm', 'en_US');
  static final DateFormat _dateOnly = DateFormat('yyyy/MM/dd', 'en_US');

  static String usd(double value, {bool showDecimals = true}) {
    final fmt = showDecimals ? _usdExact : _usdWhole;
    return '\$${fmt.format(value)}';
  }

  static String usdCompact(double value) {
    final abs = value.abs();
    if (abs >= 1000000) return '\$${(value / 1000000).toStringAsFixed(1)}M';
    if (abs >= 1000) return '\$${(value / 1000).toStringAsFixed(1)}K';
    return '\$${value.toStringAsFixed(0)}';
  }

  static String syp(double value) => '${_sypFmt.format(value)} ل.س';

  static String currency(double value, String code) {
    if (code.toUpperCase() == 'SYP') return syp(value);
    return usd(value);
  }

  static String intCount(num value) => _usdWhole.format(value.round());

  static String percent(double value) => '${value.toStringAsFixed(1)}%';

  static String dateTime(DateTime date) => _dateTime.format(date);

  static String dateOnly(DateTime date) => _dateOnly.format(date);
}
