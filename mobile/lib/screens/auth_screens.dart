import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../state.dart';
import '../ui.dart';

/// Desenli koyu zemin: giriş ve kayıt ekranlarının arka planı.
class _HeroBackground extends StatelessWidget {
  final Widget child;

  const _HeroBackground({required this.child});

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: const BoxDecoration(
        gradient: LinearGradient(
          colors: [Color(0xFF0B1324), Color(0xFF16386B), Color(0xFF1B6E8C)],
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ),
      ),
      child: Stack(children: [
        const Positioned.fill(child: CustomPaint(painter: StarPatternPainter(color: Color(0x18FFFFFF), cell: 54))),
        Positioned(
          top: -60,
          right: -50,
          child: Icon(Icons.mosque, size: 260, color: Colors.white.withAlpha(16)),
        ),
        SafeArea(child: child),
      ]),
    );
  }
}

class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends ConsumerState<LoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _busy = false;
  bool _obscure = true;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _login([String? email, String? password]) async {
    setState(() => _busy = true);
    try {
      await ref.read(authProvider.notifier).login(email ?? _email.text, password ?? _password.text);
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _editServer() async {
    final api = ref.read(apiProvider);
    final ctrl = TextEditingController(text: api.baseUrl);
    final result = await showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Sunucu adresi'),
        content: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
          TextField(controller: ctrl, decoration: const InputDecoration(labelText: 'Backend URL')),
          const SizedBox(height: 10),
          const Text(
            'Android emülatörü: http://10.0.2.2:8080\nTarayıcı / iOS simülatörü: http://localhost:8080\n'
            'Gerçek telefon: bilgisayarın yerel IP adresi, örn. http://192.168.1.20:8080',
            style: TextStyle(fontSize: 12, color: kMuted),
          ),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Vazgeç')),
          FilledButton(onPressed: () => Navigator.pop(ctx, ctrl.text), child: const Text('Kaydet')),
        ],
      ),
    );
    if (result != null && result.trim().isNotEmpty) {
      await ref.read(authProvider.notifier).setBaseUrl(result);
      if (mounted) setState(() {});
    }
  }

  @override
  Widget build(BuildContext context) {
    final api = ref.watch(apiProvider);
    return Scaffold(
      body: _HeroBackground(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(20, 28, 20, 20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 440),
              child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
                // ---------------------------------------------- marka
                Container(
                  width: 64,
                  height: 64,
                  alignment: Alignment.center,
                  decoration: BoxDecoration(
                    color: Colors.white.withAlpha(30),
                    borderRadius: BorderRadius.circular(20),
                    border: Border.all(color: Colors.white.withAlpha(60)),
                  ),
                  child: const Icon(Icons.account_balance_rounded, color: kGoldSoft, size: 34),
                ),
                const SizedBox(height: 20),
                Text('Akıllı Gezi', style: display(40, color: Colors.white)),
                const SizedBox(height: 6),
                Text(
                  'Şehrin her köşesinde uzman onaylı tarih.\nLisanslı acentalarla güvenli tur rezervasyonu.',
                  style: TextStyle(color: Colors.white.withAlpha(200), fontSize: 15, height: 1.45),
                ),
                const SizedBox(height: 18),
                const Wrap(spacing: 8, runSpacing: 8, children: [
                  GlassChip('Uzman onaylı içerik', icon: Icons.verified_user_outlined),
                  GlassChip('Lisanslı acentalar', icon: Icons.verified_outlined),
                  GlassChip('Akıllı rota', icon: Icons.route_outlined),
                ]),
                const SizedBox(height: 28),

                // ---------------------------------------------- form kartı
                Container(
                  padding: const EdgeInsets.all(22),
                  decoration: BoxDecoration(
                    color: kSurface,
                    borderRadius: BorderRadius.circular(24),
                    boxShadow: const [BoxShadow(color: Color(0x40000000), blurRadius: 30, offset: Offset(0, 12))],
                  ),
                  child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
                    Text('Giriş yap', style: display(24)),
                    const SizedBox(height: 4),
                    const GoldRule(),
                    const SizedBox(height: 18),
                    TextField(
                      controller: _email,
                      keyboardType: TextInputType.emailAddress,
                      decoration: const InputDecoration(labelText: 'E-posta', prefixIcon: Icon(Icons.mail_outline)),
                    ),
                    const SizedBox(height: 12),
                    TextField(
                      controller: _password,
                      obscureText: _obscure,
                      decoration: InputDecoration(
                        labelText: 'Şifre',
                        prefixIcon: const Icon(Icons.lock_outline),
                        suffixIcon: IconButton(
                          icon: Icon(_obscure ? Icons.visibility_outlined : Icons.visibility_off_outlined),
                          onPressed: () => setState(() => _obscure = !_obscure),
                        ),
                      ),
                      onSubmitted: (_) => _login(),
                    ),
                    const SizedBox(height: 18),
                    FilledButton(
                      onPressed: _busy ? null : () => _login(),
                      child: Text(_busy ? 'Giriş yapılıyor…' : 'Giriş yap'),
                    ),
                    const SizedBox(height: 6),
                    TextButton(
                      onPressed: () =>
                          Navigator.push(context, MaterialPageRoute(builder: (_) => const RegisterScreen())),
                      child: const Text('Hesabın yok mu? Kayıt ol'),
                    ),
                    const Padding(
                      padding: EdgeInsets.symmetric(vertical: 8),
                      child: Row(children: [
                        Expanded(child: Divider()),
                        Padding(
                          padding: EdgeInsets.symmetric(horizontal: 10),
                          child: Text('Demo hesapları', style: TextStyle(color: kMuted, fontSize: 12)),
                        ),
                        Expanded(child: Divider()),
                      ]),
                    ),
                    Row(children: [
                      Expanded(
                        child: _DemoButton(
                          name: 'Emma',
                          detail: 'Almanya · EN',
                          onTap: _busy ? null : () => _login('turist@demo.com', 'Demo1234!'),
                        ),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: _DemoButton(
                          name: 'Ahmet',
                          detail: 'Türkiye · TR',
                          onTap: _busy ? null : () => _login('turist2@demo.com', 'Demo1234!'),
                        ),
                      ),
                    ]),
                  ]),
                ),
                const SizedBox(height: 14),
                Center(
                  child: TextButton.icon(
                    onPressed: _editServer,
                    style: TextButton.styleFrom(foregroundColor: Colors.white.withAlpha(190)),
                    icon: const Icon(Icons.dns_outlined, size: 16),
                    label: Text('Sunucu: ${api.baseUrl}', style: const TextStyle(fontSize: 12)),
                  ),
                ),
              ]),
            ),
          ),
        ),
      ),
    );
  }
}

class _DemoButton extends StatelessWidget {
  final String name;
  final String detail;
  final VoidCallback? onTap;

  const _DemoButton({required this.name, required this.detail, this.onTap});

  @override
  Widget build(BuildContext context) {
    return Material(
      color: kBg,
      borderRadius: BorderRadius.circular(14),
      child: InkWell(
        borderRadius: BorderRadius.circular(14),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
          child: Row(children: [
            CircleAvatar(
              radius: 16,
              backgroundColor: kInk,
              child: Text(name[0], style: const TextStyle(color: kGoldSoft, fontWeight: FontWeight.w700)),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(name, style: const TextStyle(fontWeight: FontWeight.w700)),
                Text(detail, style: const TextStyle(color: kMuted, fontSize: 11)),
              ]),
            ),
          ]),
        ),
      ),
    );
  }
}

class RegisterScreen extends ConsumerStatefulWidget {
  const RegisterScreen({super.key});

  @override
  ConsumerState<RegisterScreen> createState() => _RegisterScreenState();
}

class _RegisterScreenState extends ConsumerState<RegisterScreen> {
  final _form = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _country = TextEditingController();
  String _lang = 'tr';
  bool _busy = false;

  @override
  void dispose() {
    _name.dispose();
    _email.dispose();
    _password.dispose();
    _country.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (!_form.currentState!.validate()) return;
    setState(() => _busy = true);
    try {
      final cc = _country.text.trim().toUpperCase();
      await ref.read(authProvider.notifier).register(
            email: _email.text,
            password: _password.text,
            fullName: _name.text,
            lang: _lang,
            countryCode: cc.isEmpty ? null : cc,
          );
      if (mounted) Navigator.of(context).popUntil((r) => r.isFirst);
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: _HeroBackground(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(20),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 440),
              child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
                Align(
                  alignment: Alignment.centerLeft,
                  child: IconButton(
                    onPressed: () => Navigator.pop(context),
                    icon: const Icon(Icons.arrow_back, color: Colors.white),
                  ),
                ),
                const SizedBox(height: 8),
                Text('Yolculuğa katıl', style: display(34, color: Colors.white)),
                const SizedBox(height: 6),
                Text('Seyahatinden önce turunu seç, şehirde tarihi keşfet.',
                    style: TextStyle(color: Colors.white.withAlpha(200))),
                const SizedBox(height: 22),
                Container(
                  padding: const EdgeInsets.all(22),
                  decoration: BoxDecoration(
                    color: kSurface,
                    borderRadius: BorderRadius.circular(24),
                    boxShadow: const [BoxShadow(color: Color(0x40000000), blurRadius: 30, offset: Offset(0, 12))],
                  ),
                  child: Form(
                    key: _form,
                    child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
                      TextFormField(
                        controller: _name,
                        decoration: const InputDecoration(labelText: 'Ad soyad', prefixIcon: Icon(Icons.person_outline)),
                        validator: (v) => (v == null || v.trim().isEmpty) ? 'Zorunlu' : null,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        controller: _email,
                        keyboardType: TextInputType.emailAddress,
                        decoration: const InputDecoration(labelText: 'E-posta', prefixIcon: Icon(Icons.mail_outline)),
                        validator: (v) => (v == null || !v.contains('@')) ? 'Geçerli bir e-posta girin' : null,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        controller: _password,
                        obscureText: true,
                        decoration: const InputDecoration(
                            labelText: 'Şifre (en az 8 karakter)', prefixIcon: Icon(Icons.lock_outline)),
                        validator: (v) => (v == null || v.length < 8) ? 'En az 8 karakter' : null,
                      ),
                      const SizedBox(height: 16),
                      const Text('İçerik dili', style: TextStyle(fontWeight: FontWeight.w600)),
                      const SizedBox(height: 8),
                      SegmentedButton<String>(
                        segments: const [
                          ButtonSegment(value: 'tr', label: Text('Türkçe')),
                          ButtonSegment(value: 'en', label: Text('English')),
                        ],
                        selected: {_lang},
                        onSelectionChanged: (s) => setState(() => _lang = s.first),
                      ),
                      const SizedBox(height: 16),
                      TextFormField(
                        controller: _country,
                        maxLength: 2,
                        textCapitalization: TextCapitalization.characters,
                        decoration: const InputDecoration(
                          labelText: 'Ülke kodu (isteğe bağlı, örn. DE)',
                          prefixIcon: Icon(Icons.public),
                        ),
                        validator: (v) {
                          final t = (v ?? '').trim();
                          if (t.isEmpty) return null;
                          return RegExp(r'^[A-Za-z]{2}$').hasMatch(t) ? null : 'İki harfli ISO kodu';
                        },
                      ),
                      const SizedBox(height: 8),
                      FilledButton(
                        onPressed: _busy ? null : _submit,
                        child: Text(_busy ? 'Kaydediliyor…' : 'Hesap oluştur'),
                      ),
                    ]),
                  ),
                ),
              ]),
            ),
          ),
        ),
      ),
    );
  }
}
