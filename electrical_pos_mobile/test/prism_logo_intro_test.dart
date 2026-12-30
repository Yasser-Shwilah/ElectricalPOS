import 'package:electrical_pos_mobile/core/state/app_controller.dart';
import 'package:electrical_pos_mobile/core/widgets/prism_logo_intro.dart';
import 'package:electrical_pos_mobile/main.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() {
  testWidgets('PrismLogoIntro renders strictly the logo with zero text or interactive controls', (tester) async {
    var finishedCount = 0;

    await tester.pumpWidget(
      MaterialApp(
        home: PrismLogoIntro(
          onFinished: () => finishedCount++,
        ),
      ),
    );

    // Sample across all 4 animation phases
    for (final ms in [0, 300, 900, 1600, 2100]) {
      await tester.pump(Duration(milliseconds: ms == 0 ? 0 : 300));
      expect(find.byType(Text), findsNothing);
      expect(find.byType(RichText), findsNothing);
      expect(find.byType(ElevatedButton), findsNothing);
      expect(find.byType(TextButton), findsNothing);
      expect(find.byType(IconButton), findsNothing);
      expect(find.byType(OutlinedButton), findsNothing);
      expect(find.byType(CircularProgressIndicator), findsNothing);
      expect(find.byType(Icon), findsNothing);
    }

    // Complete remaining duration and confirm single callback invocation
    await tester.pump(const Duration(milliseconds: 2600));
    expect(finishedCount, 1);
  });

  testWidgets('PrismLogoIntro respects reduced-motion preferences', (tester) async {
    var finished = false;

    await tester.pumpWidget(
      MediaQuery(
        data: const MediaQueryData(disableAnimations: true),
        child: MaterialApp(
          home: PrismLogoIntro(
            onFinished: () => finished = true,
          ),
        ),
      ),
    );

    await tester.pump();
    await tester.pump(const Duration(milliseconds: 400));
    expect(finished, isTrue);
  });

  testWidgets('ElectricalPosApp plays intro once on cold start and does not replay on resume', (tester) async {
    tester.view.physicalSize = const Size(412, 915);
    tester.view.devicePixelRatio = 1.0;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);

    SharedPreferences.setMockInitialValues({});
    final controller = AppController();
    await controller.init();

    await tester.pumpWidget(ElectricalPosApp(controller: controller));

    // Intro active on cold start
    expect(find.byType(PrismLogoIntro), findsOneWidget);

    // Advance past intro completion (2450ms)
    await tester.pump(const Duration(milliseconds: 1200));
    await tester.pump(const Duration(milliseconds: 1400));
    await tester.pump();

    // Intro removed and underlying LoginScreen revealed seamlessly
    expect(find.byType(PrismLogoIntro), findsNothing);
    expect(find.text('مركز الحاج حساني'), findsOneWidget);

    // Simulate valid background -> resume lifecycle sequence
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.inactive);
    await tester.pump();
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.hidden);
    await tester.pump();
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.paused);
    await tester.pump();
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.hidden);
    await tester.pump();
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.inactive);
    await tester.pump();
    tester.binding.handleAppLifecycleStateChanged(AppLifecycleState.resumed);
    await tester.pump();

    // Intro MUST NOT replay on background resume
    expect(find.byType(PrismLogoIntro), findsNothing);
    expect(find.text('مركز الحاج حساني'), findsOneWidget);
  });
}
