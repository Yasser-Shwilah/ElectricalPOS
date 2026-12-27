import 'package:electrical_pos_mobile/core/state/app_controller.dart';
import 'package:electrical_pos_mobile/main.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  testWidgets('Renders Arabic login screen with Demo button', (tester) async {
    SharedPreferences.setMockInitialValues({});
    final controller = AppController();
    await controller.init();

    await tester.pumpWidget(ElectricalPosApp(controller: controller));
    await tester.pump(const Duration(milliseconds: 500));

    expect(find.text('مركز الحاج حساني'), findsOneWidget);
    expect(find.text('دخول فوري بوضع التجربة (Demo)'), findsOneWidget);
  });
}
