import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import 'core/state/app_controller.dart';
import 'core/theme/app_theme.dart';
import 'core/theme/app_tokens.dart';
import 'features/auth/login_screen.dart';
import 'features/shell/main_shell.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  final controller = AppController();
  await controller.init();
  runApp(ElectricalPosApp(controller: controller));
}

class ElectricalPosApp extends StatelessWidget {
  final AppController controller;
  const ElectricalPosApp({super.key, required this.controller});

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (_, _) {
        final dark = controller.isDarkMode;
        return AnnotatedRegion<SystemUiOverlayStyle>(
          value: SystemUiOverlayStyle(
            statusBarColor: Colors.transparent,
            statusBarIconBrightness: dark ? Brightness.light : Brightness.dark,
            statusBarBrightness: dark ? Brightness.dark : Brightness.light,
            systemNavigationBarColor: Colors.transparent,
            systemNavigationBarIconBrightness: dark ? Brightness.light : Brightness.dark,
          ),
          child: MaterialApp(
            title: 'مركز الحاج حساني POS',
            debugShowCheckedModeBanner: false,
            theme: AppTheme.light(),
            darkTheme: AppTheme.dark(),
            themeMode: dark ? ThemeMode.dark : ThemeMode.light,
            builder: (context, child) => Directionality(
              textDirection: TextDirection.rtl,
              child: child ?? const SizedBox.shrink(),
            ),
            home: AnimatedSwitcher(
              duration: AppTokens.medium,
              switchInCurve: AppTokens.easeOut,
              switchOutCurve: Curves.easeIn,
              transitionBuilder: (child, anim) => FadeTransition(
                opacity: anim,
                child: ScaleTransition(
                  scale: Tween<double>(begin: 0.985, end: 1.0).animate(anim),
                  child: child,
                ),
              ),
              child: controller.currentUser == null
                  ? LoginScreen(key: const ValueKey('login'), controller: controller)
                  : MainShell(key: const ValueKey('shell'), controller: controller),
            ),
          ),
        );
      },
    );
  }
}
