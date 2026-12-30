import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';
import 'core/state/app_controller.dart';
import 'core/theme/app_theme.dart';
import 'core/theme/app_tokens.dart';
import 'core/widgets/prism_logo_intro.dart';
import 'features/auth/login_screen.dart';
import 'features/shell/main_shell.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  final controller = AppController();
  await controller.init();
  runApp(ElectricalPosApp(controller: controller));
}

class ElectricalPosApp extends StatefulWidget {
  final AppController controller;
  final bool showIntroOnColdStart;

  const ElectricalPosApp({
    super.key,
    required this.controller,
    this.showIntroOnColdStart = true,
  });

  @override
  State<ElectricalPosApp> createState() => _ElectricalPosAppState();
}

class _ElectricalPosAppState extends State<ElectricalPosApp> {
  late bool _showIntro;

  @override
  void initState() {
    super.initState();
    _showIntro = widget.showIntroOnColdStart;
  }

  @override
  Widget build(BuildContext context) {
    final controller = widget.controller;
    return ListenableBuilder(
      listenable: controller,
      builder: (_, _) {
        final dark = controller.isDarkMode;
        final useDarkBars = _showIntro || dark;
        return AnnotatedRegion<SystemUiOverlayStyle>(
          value: SystemUiOverlayStyle(
            statusBarColor: Colors.transparent,
            statusBarIconBrightness: useDarkBars ? Brightness.light : Brightness.dark,
            statusBarBrightness: useDarkBars ? Brightness.dark : Brightness.light,
            systemNavigationBarColor: Colors.transparent,
            systemNavigationBarIconBrightness: useDarkBars ? Brightness.light : Brightness.dark,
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
            home: Stack(
              fit: StackFit.expand,
              children: [
                AnimatedSwitcher(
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
                if (_showIntro)
                  PrismLogoIntro(
                    key: const ValueKey('prism_logo_intro'),
                    onFinished: () {
                      if (mounted) {
                        setState(() => _showIntro = false);
                      }
                    },
                  ),
              ],
            ),
          ),
        );
      },
    );
  }
}
