import 'package:material_ui/material_ui.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';
import '../../core/theme/app_tokens.dart';
import '../../core/widgets/liquid_glass.dart';

class LoginScreen extends StatefulWidget {
  final AppController controller;
  const LoginScreen({super.key, required this.controller});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _userCtrl = TextEditingController();
  final _passCtrl = TextEditingController();
  bool _obscure = true;
  int _shakeKey = 0;

  @override
  void dispose() {
    _userCtrl.dispose();
    _passCtrl.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    FocusScope.of(context).unfocus();
    final ok = await widget.controller.login(_userCtrl.text, _passCtrl.text);
    if (!ok && mounted) setState(() => _shakeKey++);
  }

  void _openServerSheet() {
    final urlCtrl = TextEditingController(text: widget.controller.serverUrl);
    String? statusMsg;
    bool isSuccess = false;
    bool testing = false;

    showLiquidGlassSheet(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) => Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Row(
              children: [
                Container(
                  width: 40,
                  height: 40,
                  decoration: BoxDecoration(
                    color: ctx.accentColor.withValues(alpha: 0.11),
                    borderRadius: BorderRadius.circular(12),
                  ),
                  child: Icon(Icons.dns_rounded, color: ctx.accentColor, size: 20),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('إعدادات الاتصال بالسيرفر', style: Theme.of(ctx).textTheme.titleLarge),
                      Text('الشبكة المحلية Wi-Fi أو عبر Tailscale', style: Theme.of(ctx).textTheme.bodySmall),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 18),
            TextField(
              controller: urlCtrl,
              textDirection: TextDirection.ltr,
              keyboardType: TextInputType.url,
              decoration: const InputDecoration(
                labelText: 'عنوان API',
                hintText: 'http://192.168.1.100:5000',
                prefixIcon: Icon(Icons.link_rounded),
              ),
            ),
            if (statusMsg != null) ...[
              const SizedBox(height: 12),
              LiquidGlassSurface(
                tier: GlassTier.inset,
                borderRadius: AppTokens.rSm,
                tintColor: isSuccess ? ctx.successColor : ctx.dangerColor,
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 9),
                child: Row(
                  children: [
                    Icon(
                      isSuccess ? Icons.check_circle_outline_rounded : Icons.error_outline_rounded,
                      size: 17,
                      color: isSuccess ? ctx.successColor : ctx.dangerColor,
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: Text(
                        statusMsg!,
                        style: TextStyle(
                          fontSize: 12.5,
                          fontWeight: FontWeight.w600,
                          color: isSuccess ? ctx.successColor : ctx.dangerColor,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ],
            const SizedBox(height: 18),
            Row(
              children: [
                Expanded(
                  child: LiquidGlassButton(
                    label: 'فحص الاتصال',
                    icon: Icons.wifi_tethering_rounded,
                    variant: LiquidButtonVariant.secondary,
                    isLoading: testing,
                    height: 48,
                    onTap: () async {
                      setSheetState(() => testing = true);
                      await widget.controller.setServerUrl(urlCtrl.text);
                      final ok = await widget.controller.testConnection();
                      setSheetState(() {
                        testing = false;
                        isSuccess = ok;
                        statusMsg = ok ? 'تم الاتصال بالسيرفر بنجاح' : 'تعذر الوصول إلى السيرفر، تحقق من العنوان';
                      });
                    },
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: LiquidGlassButton(
                    label: 'حفظ العنوان',
                    icon: Icons.check_rounded,
                    height: 48,
                    onTap: () async {
                      await widget.controller.setServerUrl(urlCtrl.text);
                      if (ctx.mounted) Navigator.pop(ctx);
                    },
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    return Scaffold(
      body: LiquidGlassCanvas(
        child: SafeArea(
          child: Column(
            children: [
              // Refined Minimal Top Glass Chrome
              Padding(
                padding: const EdgeInsets.fromLTRB(20, 12, 20, 0),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    LiquidGlassIconButton(
                      icon: Icons.tune_rounded,
                      tooltip: 'إعدادات السيرفر',
                      onTap: _openServerSheet,
                    ),
                    LiquidGlassIconButton(
                      icon: c.isDarkMode ? Icons.light_mode_outlined : Icons.dark_mode_outlined,
                      tooltip: 'تغيير المظهر',
                      onTap: c.toggleTheme,
                    ),
                  ],
                ),
              ),

              // Centered Architectural Login Card
              Expanded(
                child: Center(
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 16),
                    physics: const BouncingScrollPhysics(),
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 420),
                      child: Column(
                        children: [
                          // Crisp minimalist brand emblem
                          FadeSlideIn(
                            child: LiquidGlassSurface(
                              tier: GlassTier.elevated,
                              width: 72,
                              height: 72,
                              borderRadius: 22,
                              child: Center(
                                child: Container(
                                  width: 48,
                                  height: 48,
                                  decoration: BoxDecoration(
                                    gradient: context.isDark
                                        ? AppColors.primaryButtonDarkGradient
                                        : AppColors.primaryButtonGradient,
                                    borderRadius: BorderRadius.circular(15),
                                  ),
                                  child: const Icon(Icons.bolt_rounded, color: Colors.white, size: 28),
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 18),
                          FadeSlideIn(
                            delay: const Duration(milliseconds: 50),
                            child: Text('مركز الحاج حساني', style: Theme.of(context).textTheme.headlineMedium),
                          ),
                          const SizedBox(height: 4),
                          FadeSlideIn(
                            delay: const Duration(milliseconds: 90),
                            child: Text(
                              'نظام إدارة نقاط البيع للأجهزة الكهربائية',
                              style: Theme.of(context).textTheme.bodyMedium,
                              textAlign: TextAlign.center,
                            ),
                          ),
                          const SizedBox(height: 26),

                          // Primary Liquid Glass Form Surface
                          FadeSlideIn(
                            delay: const Duration(milliseconds: 130),
                            child: ShakeWidget(
                              trigger: _shakeKey,
                              child: LiquidGlassSurface(
                                tier: GlassTier.elevated,
                                borderRadius: AppTokens.rXl,
                                padding: const EdgeInsets.all(22),
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.stretch,
                                  children: [
                                    Text('تسجيل الدخول', style: Theme.of(context).textTheme.titleLarge),
                                    const SizedBox(height: 4),
                                    Text('استخدم بيانات حسابك في النظام للبدء',
                                        style: Theme.of(context).textTheme.bodySmall),
                                    const SizedBox(height: 18),
                                    TextField(
                                      controller: _userCtrl,
                                      textInputAction: TextInputAction.next,
                                      decoration: const InputDecoration(
                                        labelText: 'اسم المستخدم',
                                        prefixIcon: Icon(Icons.person_outline_rounded, size: 20),
                                      ),
                                    ),
                                    const SizedBox(height: 12),
                                    TextField(
                                      controller: _passCtrl,
                                      obscureText: _obscure,
                                      textInputAction: TextInputAction.done,
                                      onSubmitted: (_) => _submit(),
                                      decoration: InputDecoration(
                                        labelText: 'كلمة المرور',
                                        prefixIcon: const Icon(Icons.lock_outline_rounded, size: 20),
                                        suffixIcon: IconButton(
                                          onPressed: () => setState(() => _obscure = !_obscure),
                                          icon: Icon(
                                            _obscure ? Icons.visibility_outlined : Icons.visibility_off_outlined,
                                            size: 20,
                                            color: context.mutedColor,
                                          ),
                                        ),
                                      ),
                                    ),
                                    if (c.errorMessage != null) ...[
                                      const SizedBox(height: 12),
                                      LiquidGlassSurface(
                                        tier: GlassTier.inset,
                                        borderRadius: AppTokens.rSm,
                                        tintColor: context.dangerColor,
                                        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                                        child: Row(
                                          children: [
                                            Icon(Icons.error_outline_rounded, color: context.dangerColor, size: 18),
                                            const SizedBox(width: 8),
                                            Expanded(
                                              child: Text(
                                                c.errorMessage!,
                                                style: TextStyle(
                                                  fontSize: 12,
                                                  fontWeight: FontWeight.w600,
                                                  color: context.dangerColor,
                                                ),
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                    ],
                                    const SizedBox(height: 18),
                                    LiquidGlassButton(
                                      label: 'تسجيل الدخول',
                                      icon: Icons.arrow_back_rounded,
                                      isLoading: c.isLoading,
                                      height: 50,
                                      onTap: _submit,
                                    ),
                                    const SizedBox(height: 10),
                                    LiquidGlassButton(
                                      label: 'دخول فوري بوضع التجربة (Demo)',
                                      icon: Icons.play_circle_outline_rounded,
                                      variant: LiquidButtonVariant.secondary,
                                      height: 46,
                                      onTap: () => widget.controller.enterDemoMode(),
                                    ),
                                  ],
                                ),
                              ),
                            ),
                          ),
                          const SizedBox(height: 18),

                          // Quiet Server Endpoint Pill
                          PressBounce(
                            onTap: _openServerSheet,
                            child: LiquidGlassSurface(
                              tier: GlassTier.inset,
                              borderRadius: AppTokens.rPill,
                              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 7),
                              child: Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Icon(Icons.dns_outlined, size: 14, color: context.mutedColor),
                                  const SizedBox(width: 7),
                                  Text(
                                    c.serverUrl,
                                    textDirection: TextDirection.ltr,
                                    style: Theme.of(context).textTheme.bodySmall?.copyWith(fontFeatures: AppTokens.tabular),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
