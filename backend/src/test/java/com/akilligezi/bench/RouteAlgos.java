package com.akilligezi.bench;

import com.akilligezi.common.Geo;

import java.util.*;

/** RouteService ile birebir aynı NN + 2-opt mantığının ölçüm amaçlı kopyası, ayrıca kesin (DP) çözümler. */
public final class RouteAlgos {
    public record P(long id, double lat, double lng, int visit, String cat) {}

    static final double WALK = 75, DETOUR = 1.3;

    static int walkMin(double a, double b, double c, double d) {
        return (int) Math.ceil(Geo.distanceM(a, b, c, d) * DETOUR / WALK);
    }

    static List<P> nn(List<P> cand, double sLat, double sLng, int budget) {
        List<P> order = new ArrayList<>();
        Set<P> rem = new LinkedHashSet<>(cand);
        double lat = sLat, lng = sLng; int used = 0;
        while (!rem.isEmpty()) {
            P best = null; int bw = Integer.MAX_VALUE;
            for (P p : rem) { int w = walkMin(lat, lng, p.lat(), p.lng()); if (w < bw) { bw = w; best = p; } }
            rem.remove(best);
            if (used + bw + best.visit() <= budget) { order.add(best); used += bw + best.visit(); lat = best.lat(); lng = best.lng(); }
        }
        return order;
    }

    static double pathCost(List<P> o, double sLat, double sLng) {
        double c = 0, lat = sLat, lng = sLng;
        for (P p : o) { c += Geo.distanceM(lat, lng, p.lat(), p.lng()); lat = p.lat(); lng = p.lng(); }
        return c;
    }

    static void twoOpt(List<P> order, double sLat, double sLng) {
        if (order.size() < 3) return;
        boolean improved = true; int guard = 0;
        while (improved && guard++ < 100) {
            improved = false;
            double best = pathCost(order, sLat, sLng);
            for (int i = 0; i < order.size() - 1; i++)
                for (int k = i + 1; k < order.size(); k++) {
                    Collections.reverse(order.subList(i, k + 1));
                    double c = pathCost(order, sLat, sLng);
                    if (c + 1e-6 < best) { best = c; improved = true; } else Collections.reverse(order.subList(i, k + 1));
                }
        }
    }

    static int walkTotal(List<P> o, double sLat, double sLng) {
        int t = 0; double lat = sLat, lng = sLng;
        for (P p : o) { t += walkMin(lat, lng, p.lat(), p.lng()); lat = p.lat(); lng = p.lng(); }
        return t;
    }

    static int visitTotal(List<P> o) { return o.stream().mapToInt(P::visit).sum(); }

    /** Sistemle aynı: NN, 2-opt, bütçe aşılırsa NN sırasına dön. */
    static List<P> system(List<P> cand, double sLat, double sLng, int budget) {
        List<P> o = nn(cand, sLat, sLng, budget);
        List<P> g = new ArrayList<>(o);
        twoOpt(o, sLat, sLng);
        if (walkTotal(o, sLat, sLng) + visitTotal(o) > budget) return g;
        return o;
    }

    /** Verilen kümenin başlangıç sabit açık yol için en kısa (dakika) sıralaması; Held-Karp. */
    static int optimalOrderWalk(List<P> set, double sLat, double sLng) {
        int n = set.size();
        if (n == 0) return 0;
        int[][] d = new int[n][n]; int[] s = new int[n];
        for (int i = 0; i < n; i++) { s[i] = walkMin(sLat, sLng, set.get(i).lat(), set.get(i).lng());
            for (int j = 0; j < n; j++) d[i][j] = walkMin(set.get(i).lat(), set.get(i).lng(), set.get(j).lat(), set.get(j).lng()); }
        int F = 1 << n; int INF = Integer.MAX_VALUE / 4;
        int[][] dp = new int[F][n];
        for (int[] r : dp) Arrays.fill(r, INF);
        for (int i = 0; i < n; i++) dp[1 << i][i] = s[i];
        for (int m = 1; m < F; m++) for (int l = 0; l < n; l++) { int v = dp[m][l]; if (v >= INF) continue;
            for (int k = 0; k < n; k++) if ((m & (1 << k)) == 0) { int nm = m | (1 << k); int nv = v + d[l][k]; if (nv < dp[nm][k]) dp[nm][k] = nv; } }
        int best = INF; for (int l = 0; l < n; l++) best = Math.min(best, dp[F - 1][l]);
        return best;
    }

    /** Kesin orienteering (birim ödül): bütçeye sığan en çok durak, eşitlikte en kısa yürüyüş. [durak, yürüyüş] */
    static int[] exactMaxStops(List<P> cand, double sLat, double sLng, int budget) {
        int n = cand.size();
        if (n == 0) return new int[]{0, 0};
        int[][] d = new int[n][n]; int[] s = new int[n];
        for (int i = 0; i < n; i++) { s[i] = walkMin(sLat, sLng, cand.get(i).lat(), cand.get(i).lng());
            for (int j = 0; j < n; j++) d[i][j] = walkMin(cand.get(i).lat(), cand.get(i).lng(), cand.get(j).lat(), cand.get(j).lng()); }
        int F = 1 << n; int INF = Integer.MAX_VALUE / 4;
        int[] vis = new int[F];
        for (int m = 1; m < F; m++) { int low = Integer.numberOfTrailingZeros(m); vis[m] = vis[m & (m - 1)] + cand.get(low).visit(); }
        int[][] dp = new int[F][n];
        for (int[] r : dp) Arrays.fill(r, INF);
        for (int i = 0; i < n; i++) if (s[i] + cand.get(i).visit() <= budget) dp[1 << i][i] = s[i];
        int bestStops = 0, bestWalk = 0;
        for (int m = 1; m < F; m++) for (int l = 0; l < n; l++) { int v = dp[m][l]; if (v >= INF) continue;
            int c = Integer.bitCount(m);
            if (c > bestStops || (c == bestStops && v < bestWalk)) { bestStops = c; bestWalk = v; }
            for (int k = 0; k < n; k++) if ((m & (1 << k)) == 0) { int nm = m | (1 << k); int nv = v + d[l][k];
                if (nv + vis[nm] <= budget && nv < dp[nm][k]) dp[nm][k] = nv; } }
        return new int[]{bestStops, bestWalk};
    }
}
