import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'screens/auth_screens.dart';
import 'screens/shell.dart';
import 'state.dart';
import 'ui.dart';

void main() {
  runApp(const ProviderScope(child: AkilliGeziApp()));
}

class AkilliGeziApp extends ConsumerWidget {
  const AkilliGeziApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final auth = ref.watch(authProvider);
    Widget home;
    if (auth.restoring) {
      home = const Scaffold(body: Loading());
    } else if (auth.loggedIn) {
      home = const HomeShell();
    } else {
      home = const LoginScreen();
    }
    return MaterialApp(
      title: 'Akıllı Gezi',
      debugShowCheckedModeBanner: false,
      theme: buildTheme(),
      home: home,
    );
  }
}
