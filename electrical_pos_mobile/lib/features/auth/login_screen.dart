import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import '../../core/motion/motion_widgets.dart';
import '../../core/state/app_controller.dart';
import '../../core/theme/app_colors.dart';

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
    bool testing = false;

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Colors.transparent,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setSheetState) => Padding(
          padding: EdgeInsets.only(bottom: MediaQuery.of(ctx).viewInsets.bottom),
          child: Container(
            padding: const EdgeInsets.fromLTRB(22, 14, 22, 26),
            decoration: BoxDecoration(
              color: ctx.surfaceColor,
              borderRadius: const BorderRadius.vertical(top: Radius.circular(26)),
              border: Border.all(color: ctx.borderColor),
            ),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Center(
                  child: Container(
                    width: 40,
                    height: 4,
                    decoration: BoxDecoration(
                      color: ctx.borderColor,
                      borderRadius: BorderRadius.circular(99),
                    ),
                  ),
                ),
                const SizedBox(height: 18),
                Text('إعدادات الاتصال بالسيرفر',
                    style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700, color: ctx.textColor)),
                const SizedBox(height: 6),
                Text(
                  'أدخل عنوان IP الخاص بكمبيوتر المحل (داخل الشبكة أو عبر Tailscale):',
                  style: TextStyle(fontSize: 12.5, color: ctx.mutedColor),
                ),
                const SizedBox(height: 16),
                TextField(
                  controller: urlCtrl,
                  textDirection: TextDirection.ltr,
                  decoration: const InputDecoration(
                    labelText: 'عنوان API',
                    hintText: 'http://192.168.1.100:5000',
                    prefixIcon: Icon(Icons.dns_rounded),
                  ),
                ),
                if (statusMsg != null) ...[
                  const SizedBox(height: 10),
                  Text(
                    statusMsg!,
                    style: TextStyle(
                      fontSize: 12.5,
                      fontWeight: FontWeight.w600,
                      color: statusMsg!.startsWith('متصل') ? AppColors.emeraldLight : AppColors.roseLight,
                    ),
                  ),
                ],
                const SizedBox(height: 18),
                Row(
                  children: [
                    Expanded(
                      child: OutlinedButton.icon(
                        onPressed: testing
                            ? null
                            : () async {
                                setSheetState(() => testing = true);
                                await widget.controller.setServerUrl(urlCtrl.text);
                                final ok = await widget.controller.testConnection();
                                setSheetState(() {
                                  testing = false;
                                  statusMsg = ok ? 'متصل بالسيرفر بنجاح!' : 'تعذر الوصول إلى السيرفر';
                                });
                              },
                        icon: testing
                            ? const SizedBox(width: 16, height: 16, child: CircularProgressIndicator(strokeWidth: 2))
                            : const Icon(Icons.wifi_tethering_rounded),
                        label: const Text('فحص الاتصال'),
                        style: OutlinedButton.styleFrom(
                          padding: const EdgeInsets.symmetric(vertical: 14),
                          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                        ),
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: PressBounce(
                        onTap: () async {
                          await widget.controller.setServerUrl(urlCtrl.text);
                          if (ctx.mounted) Navigator.pop(ctx);
                        },
                        child: Container(
                          padding: const EdgeInsets.symmetric(vertical: 14),
                          decoration: BoxDecoration(
                            gradient: AppColors.brandGradient,
                            borderRadius: BorderRadius.circular(14),
                          ),
                          child: const Center(
                            child: Text('حفظ العنوان',
                                style: TextStyle(color: Colors.white, fontWeight: FontWeight.w700)),
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final c = widget.controller;
    return Scaffold(
      body: Stack(
        children: [
          // Deep Executive Hero Gradient Background
          Container(decoration: const BoxDecoration(gradient: AppColors.heroGradient)),
          const Positioned(
            top: -70,
            left: -50,
            child: AmbientOrb(size: 260, color: Color(0x554F46E5)),
          ),
          const Positioned(
            bottom: 120,
            right: -60,
            child: AmbientOrb(size: 220, color: Color(0x4010B981), duration: Duration(seconds: 8)),
          ),
          SafeArea(
            child: Center(
              child: SingleChildScrollView(
                padding: const EdgeInsets.symmetric(horizontal: 22, vertical: 20),
                child: Column(
                  children: [
                    // Top Server Settings & Theme Controls
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        _TopGlassIcon(
                          icon: Icons.settings_ethernet_rounded,
                          tooltip: 'إعداد السيرفر',
                          onTap: _openServerSheet,
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                          decoration: BoxDecoration(
                            color: Colors.white.withValues(alpha: 0.10),
                            borderRadius: BorderRadius.circular(99),
                            border: Border.all(color: Colors.white.withValues(alpha: 0.14)),
                          ),
                          child: const Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              CircleAvatar(radius: 3.5, backgroundColor: AppColors.emeraldLight),
                              SizedBox(width: 7),
                              Text('الإصدار الاحترافي 120fps',
                                  style: TextStyle(color: Colors.white70, fontSize: 11.5, fontWeight: FontWeight.w600)),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 30),

                    // Glowing Logo Emblem
                    FadeSlideIn(
                      child: Container(
                        width: 78,
                        height: 78,
                        decoration: BoxDecoration(
                          gradient: AppColors.brandGradient,
                          borderRadius: BorderRadius.circular(24),
                          boxShadow: [
                            BoxShadow(
                              color: AppColors.indigoLight.withValues(alpha: 0.55),
                              blurRadius: 30,
                              spreadRadius: 2,
                            ),
                          ],
                          border: Border.all(color: Colors.white.withValues(alpha: 0.3)),
                        ),
                        child: const Icon(Icons.bolt_rounded, color: Colors.white, size: 42),
                      ),
                    ),
                    const SizedBox(height: 18),
                    const FadeSlideIn(
                      delay: Duration(milliseconds: 80),
                      child: Text(
                        'مركز الحاج حساني',
                        style: TextStyle(color: Colors.white, fontSize: 24, fontWeight: FontWeight.w700),
                      ),
                    ),
                    const FadeSlideIn(
                      delay: Duration(milliseconds: 140),
                      child: Text(
                        'نظام نقاط البيع الكهربائية — تطبيق الأندرويد',
                        style: TextStyle(color: Color(0xFFCBD5E1), fontSize: 13),
                      ),
                    ),
                    const SizedBox(height: 28),

                    // Login Card with Shake Error
                    FadeSlideIn(
                      delay: const Duration(milliseconds: 200),
                      child: ShakeWidget(
                        trigger: _shakeKey,
                        child: Container(
                          padding: const EdgeInsets.all(22),
                          decoration: BoxDecoration(
                            color: Colors.white.withValues(alpha: 0.08),
                            borderRadius: BorderRadius.circular(26),
                            border: Border.all(color: Colors.white.withValues(alpha: 0.16)),
                          ),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: [
                              _DarkInput(
                                controller: _userCtrl,
                                label: 'اسم المستخدم',
                                icon: Icons.person_outline_rounded,
                              ),
                              const SizedBox(height: 14),
                              _DarkInput(
                                controller: _passCtrl,
                                label: 'كلمة المرور',
                                icon: Icons.lock_outline_rounded,
                                obscure: _obscure,
                                suffix: IconButton(
                                  onPressed: () => setState(() => _obscure = !_obscure),
                                  icon: Icon(
                                    _obscure ? Icons.visibility_outlined : Icons.visibility_off_outlined,
                                    color: Colors.white70,
                                    size: 20,
                                  ),
                                ),
                              ),
                              if (c.errorMessage != null) ...[
                                const SizedBox(height: 12),
                                Container(
                                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                                  decoration: BoxDecoration(
                                    color: AppColors.crimson.withValues(alpha: 0.18),
                                    borderRadius: BorderRadius.circular(12),
                                    border: Border.all(color: AppColors.roseLight.withValues(alpha: 0.4)),
                                  ),
                                  child: Row(
                                    children: [
                                      const Icon(Icons.error_outline_rounded, color: AppColors.roseLight, size: 18),
                                      const SizedBox(width: 8),
                                      Expanded(
                                        child: Text(c.errorMessage!,
                                            style: const TextStyle(color: Color(0xFFFECACA), fontSize: 12)),
                                      ),
                                    ],
                                  ),
                                ),
                              ],
                              const SizedBox(height: 20),

                              // Primary Sign-In Button
                              PressBounce(
                                onTap: c.isLoading ? null : _submit,
                                child: Container(
                                  height: 52,
                                  decoration: BoxDecoration(
                                    gradient: AppColors.brandGradient,
                                    borderRadius: BorderRadius.circular(16),
                                    boxShadow: [
                                      BoxShadow(
                                        color: AppColors.indigo.withValues(alpha: 0.45),
                                        blurRadius: 18,
                                        offset: const Offset(0, 8),
                                      ),
                                    ],
                                  ),
                                  child: Center(
                                    child: c.isLoading
                                        ? const SizedBox(
                                            width: 22,
                                            height: 22,
                                            child: CircularProgressIndicator(color: Colors.white, strokeWidth: 2.4),
                                          )
                                        : const Row(
                                            mainAxisSize: MainAxisSize.min,
                                            children: [
                                              Text('تسجيل الدخول',
                                                  style: TextStyle(color: Colors.white, fontSize: 15.5, fontWeight: FontWeight.w700)),
                                              SizedBox(width: 8),
                                              Icon(Icons.arrow_back_rounded, color: Colors.white, size: 19),
                                            ],
                                          ),
                                  ),
                                ),
                              ),
                              const SizedBox(height: 12),

                              // Instant Zero-Setup Demo Mode Button!
                              PressBounce(
                                onTap: () {
                                  HapticFeedback.mediumImpact();
                                  widget.controller.enterDemoMode();
                                },
                                child: Container(
                                  height: 48,
                                  decoration: BoxDecoration(
                                    color: AppColors.emerald.withValues(alpha: 0.18),
                                    borderRadius: BorderRadius.circular(16),
                                    border: Border.all(color: AppColors.emeraldLight.withValues(alpha: 0.45)),
                                  ),
                                  child: const Center(
                                    child: Row(
                                      mainAxisSize: MainAxisSize.min,
                                      children: [
                                        Icon(Icons.auto_awesome_rounded, color: Color(0xFF6EE7B7), size: 18),
                                        SizedBox(width: 8),
                                        Text('دخول فوري بوضع التجربة (Demo)',
                                            style: TextStyle(color: Color(0xFFA7F3D0), fontSize: 13.5, fontWeight: FontWeight.w700)),
                                      ],
                                    ),
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(height: 18),
                    Text(
                      'السيرفر: ${c.serverUrl}',
                      textDirection: TextDirection.ltr,
                      style: const TextStyle(color: Colors.white38, fontSize: 11.5),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _TopGlassIcon extends StatelessWidget {
  final IconData icon;
  final String tooltip;
  final VoidCallback onTap;

  const _TopGlassIcon({required this.icon, required this.tooltip, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return PressBounce(
      onTap: onTap,
      child: Tooltip(
        message: tooltip,
        child: Container(
          width: 42,
          height: 42,
          decoration: BoxDecoration(
            color: Colors.white.withValues(alpha: 0.10),
            borderRadius: BorderRadius.circular(13),
            border: Border.all(color: Colors.white.withValues(alpha: 0.15)),
          ),
          child: Icon(icon, color: Colors.white, size: 20),
        ),
      ),
    );
  }
}

class _DarkInput extends StatelessWidget {
  final TextEditingController controller;
  final String label;
  final IconData icon;
  final bool obscure;
  final Widget? suffix;

  const _DarkInput({
    required this.controller,
    required this.label,
    required this.icon,
    this.obscure = false,
    this.suffix,
  });

  @override
  Widget build(BuildContext context) {
    return TextField(
      controller: controller,
      obscureText: obscure,
      style: const TextStyle(color: Colors.white, fontSize: 14.5),
      decoration: InputDecoration(
        labelText: label,
        labelStyle: const TextStyle(color: Color(0xFF94A3B8)),
        filled: true,
        fillColor: Colors.black.withValues(alpha: 0.24),
        prefixIcon: Icon(icon, color: const Color(0xFFA5B4FC)),
        suffixIcon: suffix,
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(15),
          borderSide: BorderSide(color: Colors.white.withValues(alpha: 0.14)),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(15),
          borderSide: BorderSide(color: Colors.white.withValues(alpha: 0.14)),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(15),
          borderSide: const BorderSide(color: AppColors.indigoGlow, width: 1.5),
        ),
      ),
    );
  }
}
