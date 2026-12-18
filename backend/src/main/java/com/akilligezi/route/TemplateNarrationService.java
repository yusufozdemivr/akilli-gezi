package com.akilligezi.route;

import com.akilligezi.route.RouteDtos.StopDto;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/** Her cümle doğrudan uzman onaylı özetten gelir; kaynaksız metin üretmez. */
@Service
public class TemplateNarrationService implements NarrationService {

    @Override
    public String narrate(List<StopDto> stops, Map<Long, String> summaries, String lang) {
        boolean en = "en".equals(lang);
        if (stops.isEmpty()) {
            return en ? "No route fits the given time and filters." : "Verilen süre ve filtrelere uyan bir rota bulunamadı.";
        }
        StringBuilder sb = new StringBuilder();
        for (StopDto s : stops) {
            if (en) {
                sb.append(s.seq()).append(". ").append(s.title()).append(" — ")
                        .append(s.walkMinFromPrev()).append(" min walk, ").append(s.visitMin()).append(" min visit. ");
            } else {
                sb.append(s.seq()).append(". ").append(s.title()).append(" — ")
                        .append(s.walkMinFromPrev()).append(" dk yürüyüş, ").append(s.visitMin()).append(" dk ziyaret. ");
            }
            sb.append(summaries.getOrDefault(s.placeId(), "")).append("\n");
        }
        return sb.toString().trim();
    }

    @Override
    public String source() {
        return "TEMPLATE";
    }
}
