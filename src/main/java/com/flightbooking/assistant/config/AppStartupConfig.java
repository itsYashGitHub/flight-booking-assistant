package com.flightbooking.assistant.config;

import com.flightbooking.assistant.services.FlightBookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Configuration
public class AppStartupConfig {

	private static final Logger logger = LoggerFactory.getLogger(AppStartupConfig.class);
	private static final String TERMS_SOURCE = "terms-of-service.txt";

	@Bean
	ApplicationRunner seedDemoBookings(FlightBookingService flightBookingService) {
		return args -> flightBookingService.seedDemoDataIfEmpty();
	}

	@Bean
	ApplicationRunner ingestTermsOfService(VectorStore vectorStore,
			@Value("classpath:rag/terms-of-service.txt") Resource termsOfServiceDocs) {
		return args -> {
			try {
				List<Document> existing = vectorStore.similaritySearch(SearchRequest.builder()
						.query("Funnair Terms of Service")
						.topK(1)
						.filterExpression("source == '" + TERMS_SOURCE + "'")
						.build());

				if (existing != null && !existing.isEmpty()) {
					logger.info("Skipping RAG ingestion: '{}' is already indexed in Chroma.", TERMS_SOURCE);
					return;
				}

				List<Document> chunks = new TokenTextSplitter().transform(new TextReader(termsOfServiceDocs).read());
				List<Document> documents = new ArrayList<>();
				for (int i = 0; i < chunks.size(); i++) {
					Document chunk = chunks.get(i);
					Map<String, Object> metadata = new HashMap<>(chunk.getMetadata());
					metadata.put("source", TERMS_SOURCE);
					metadata.put("chunkIndex", i);
					String id = UUID.nameUUIDFromBytes((TERMS_SOURCE + ":" + i).getBytes(StandardCharsets.UTF_8))
							.toString();
					documents.add(new Document(id, chunk.getText(), metadata));
				}

				vectorStore.write(documents);
				logger.info("Indexed {} chunk(s) of '{}' into vector store.", documents.size(), TERMS_SOURCE);
			} catch (Exception e) {
				logger.warn("RAG ingestion failed on startup (app will still serve requests): {}", e.getMessage());
			}
		};
	}
}
