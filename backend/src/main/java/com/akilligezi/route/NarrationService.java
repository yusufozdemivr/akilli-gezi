package com.akilligezi.route;

import com.akilligezi.route.RouteDtos.StopDto;

import java.util.List;
import java.util.Map;

/**
 * Rota anlatımı üretir. LLM yalnızca bu katmanda devreye girer: rotayı seçmez ve sıralamaz.
 * Şu an şablon tabanlı uygulama kullanılıyor; LLM + RAG entegrasyonu için bu arayüzün yeni bir
 * uygulaması yazılır (yalnızca onaylı mekân metinlerini bağlam olarak verir, çıktıyı doğrular).
 */
public interface NarrationService {

    /** @param summaries placeId → onaylı özet metni (istenen dilde) */
    String narrate(List<StopDto> stops, Map<Long, String> summaries, String lang);

    /** API yanıtında gösterilir: TEMPLATE veya LLM */
    String source();
}
