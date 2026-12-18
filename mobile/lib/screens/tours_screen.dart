import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../state.dart';
import '../ui.dart';
import 'cards.dart';

class ToursScreen extends ConsumerStatefulWidget {
  const ToursScreen({super.key});

  @override
  ConsumerState<ToursScreen> createState() => _ToursScreenState();
}

class _ToursScreenState extends ConsumerState<ToursScreen> {
  final _search = TextEditingController();

  static const _langs = <String?>[null, 'tr', 'en', 'de'];

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  void _apply({String? q, String? tourLang, bool setLang = false}) {
    final cur = ref.read(tourQueryProvider);
    ref.read(tourQueryProvider.notifier).state =
        TourQuery(q: q ?? cur.q, tourLang: setLang ? tourLang : cur.tourLang);
  }

  @override
  Widget build(BuildContext context) {
    final query = ref.watch(tourQueryProvider);
    final tours = ref.watch(toursProvider);

    return Scaffold(
      body: SafeArea(
        bottom: false,
        child: NestedScrollView(
          headerSliverBuilder: (_, __) => [
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 16, 20, 4),
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text('Turlar', style: display(32)),
                  const SizedBox(height: 4),
                  const GoldRule(),
                  const SizedBox(height: 16),
                  TextField(
                    controller: _search,
                    textInputAction: TextInputAction.search,
                    decoration: InputDecoration(
                      hintText: 'Topkapı, çarşı, Bizans…',
                      prefixIcon: const Icon(Icons.search_rounded),
                      suffixIcon: query.q.isEmpty
                          ? null
                          : IconButton(
                              icon: const Icon(Icons.close_rounded),
                              onPressed: () {
                                _search.clear();
                                _apply(q: '');
                              },
                            ),
                    ),
                    onSubmitted: (v) => _apply(q: v.trim()),
                  ),
                  const SizedBox(height: 12),
                  SizedBox(
                    height: 40,
                    child: ListView(scrollDirection: Axis.horizontal, children: [
                      for (final l in _langs)
                        Padding(
                          padding: const EdgeInsets.only(right: 8),
                          child: ChoiceChip(
                            label: Text(l == null ? 'Tüm diller' : l.toUpperCase()),
                            selected: query.tourLang == l,
                            onSelected: (_) => _apply(tourLang: l, setLang: true),
                          ),
                        ),
                    ]),
                  ),
                  const SizedBox(height: 12),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                    decoration: BoxDecoration(color: kAccent.withAlpha(18), borderRadius: BorderRadius.circular(12)),
                    child: const Row(children: [
                      Icon(Icons.verified_rounded, size: 18, color: kAccent),
                      SizedBox(width: 8),
                      Expanded(
                        child: Text('Yalnızca TÜRSAB lisansı doğrulanmış acentaların turları listelenir.',
                            style: TextStyle(fontSize: 12, color: kInkSoft)),
                      ),
                    ]),
                  ),
                  const SizedBox(height: 8),
                ]),
              ),
            ),
          ],
          body: tours.when(
            loading: () => const Loading(),
            error: (e, _) => ErrorView(e, onRetry: () => ref.invalidate(toursProvider)),
            data: (list) => list.isEmpty
                ? const EmptyView(
                    icon: Icons.travel_explore_rounded,
                    title: 'Tur bulunamadı',
                    message: 'Arama ifadesini veya dil filtresini değiştirmeyi dene.',
                  )
                : RefreshIndicator(
                    color: kGold,
                    onRefresh: () async => ref.invalidate(toursProvider),
                    child: ListView.separated(
                      padding: const EdgeInsets.fromLTRB(20, 8, 20, 28),
                      itemCount: list.length,
                      separatorBuilder: (_, __) => const SizedBox(height: 14),
                      itemBuilder: (_, i) => TourCard(tour: list[i]),
                    ),
                  ),
          ),
        ),
      ),
    );
  }
}
