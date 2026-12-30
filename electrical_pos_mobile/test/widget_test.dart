import 'package:electrical_pos_mobile/core/state/app_controller.dart';
import 'package:electrical_pos_mobile/main.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  testWidgets('Liquid Glass Login renders and enters Demo Mode smoothly across all tabs', (tester) async {
    tester.view.physicalSize = const Size(412, 915);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    SharedPreferences.setMockInitialValues({});
    final controller = AppController();
    await controller.init();

    await tester.pumpWidget(ElectricalPosApp(controller: controller));
    // Complete cold-start logo-only intro (2450ms)
    await tester.pump(const Duration(milliseconds: 1300));
    await tester.pump(const Duration(milliseconds: 1300));
    await tester.pump(const Duration(milliseconds: 500));

    // Verify Login screen
    expect(find.byKey(const ValueKey('prism_logo_intro')), findsNothing);
    expect(find.text('مركز الحاج حساني'), findsOneWidget);
    expect(find.text('دخول فوري بوضع التجربة (Demo)'), findsOneWidget);

    // Enter Demo Mode
    await tester.tap(find.text('دخول فوري بوضع التجربة (Demo)'));
    await tester.pump(const Duration(milliseconds: 300));
    await tester.pump(const Duration(milliseconds: 600));

    // Verify Dashboard screen rendered with real KPI & chart cards
    expect(find.text('ملخص مبيعات اليوم'), findsOneWidget);
    await tester.scrollUntilVisible(
      find.text('الأداء المالي — آخر 7 أيام'),
      200,
      scrollable: find.byType(Scrollable).first,
    );
    expect(find.text('الأداء المالي — آخر 7 أيام'), findsOneWidget);

    // Navigate to Price List tab
    await tester.tap(find.text('الأسعار'));
    await tester.pump(const Duration(milliseconds: 400));
    expect(find.text('لائحة الأسعار والمخزون'), findsOneWidget);

    // Navigate to POS tab
    await tester.tap(find.text('البيع'));
    await tester.pump(const Duration(milliseconds: 400));
    expect(find.text('نقطة البيع'), findsOneWidget);

    // Navigate to More tab & toggle Dark Mode
    await tester.tap(find.text('المزيد'));
    await tester.pump(const Duration(milliseconds: 400));
    expect(find.text('الإدارة والإعدادات'), findsOneWidget);

    await tester.tap(find.text('داكن'));
    await tester.pump(const Duration(milliseconds: 350));
    expect(controller.isDarkMode, isTrue);
  });
}
