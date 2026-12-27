import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'core/state/app_controller.dart';
import 'core/theme/app_theme.dart';
import 'features/auth/login_screen.dart';
import 'features/shell/main_shell.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setSystemUIOverlayStyle(
    const SystemUiOverlayStyle(statusBarColor: Colors.transparent),
  );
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
        return MaterialApp(
          title: 'الحاج حساني POS',
          debugShowCheckedModeBanner: false,
          theme: AppTheme.light(),
          darkTheme: AppTheme.dark(),
          themeMode: controller.isDarkMode ? ThemeMode.dark : ThemeMode.light,
          builder: (context, child) => Directionality(
            textDirection: TextDirection.rtl,
            child: child ?? const SizedBox.shrink(),
          ),
          home: AnimatedSwitcher(
            duration: const Duration(milliseconds: 320),
            switchInCurve: Curves.easeOutCubic,
            child: controller.currentUser == null
                ? LoginScreen(key: const ValueKey('login'), controller: controller)
                : MainShell(key: const ValueKey('shell'), controller: controller),
          ),
        );
      },
    );
  }
}
