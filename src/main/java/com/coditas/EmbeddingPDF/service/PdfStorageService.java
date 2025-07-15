package com.coditas.EmbeddingPDF.service;

import com.coditas.EmbeddingPDF.config.MyTokenTextSplitter;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.PromptChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.VectorStoreChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.SAXException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PdfStorageService {                      //ETL - Extract->Transform->Load

    private ChatMemory chatMemory;
    private final JdbcChatMemoryRepository chatMemoryRepository;
    private final List<float[]> storedEmbeddings;
    private final List<String> storedTexts;
    private final TransformersEmbeddingModel embeddingModel;
    private final VectorStore vectorStore;
    private final List<Document> documents;
    private final MyTokenTextSplitter textSplitter;
    private final ChatClient chatClient;
    private final String systemPrompt = """
         You are a helpful assistant tasked with answering questions based only on the provided context and conversation memory (if available).
        
         Follow these rules:
         - Base your answer only on the context and conversation memory(if provided).
         - If the answer cannot be found in the context, reply with:
          "I don't have enough information to answer that based on the document."
         - Use professional, accurate, and complete sentences.
         - Do not speculate or hallucinate.
         - If the question is ambiguous or unclear, politely ask for clarification.
         - Don't give out the thinking process.
        """;

    public PdfStorageService(List<String> storedTexts, ChatMemory chatMemory, JdbcChatMemoryRepository chatMemoryRepository, TransformersEmbeddingModel embeddingModel
            , List<float[]> storedEmbeddings, VectorStore vectorStore, List<Document> documents, MyTokenTextSplitter textSplitter
            , ChatClient.Builder builder) {
        this.chatMemory = chatMemory;
        this.chatMemoryRepository = chatMemoryRepository;
        this.vectorStore = vectorStore;
        this.textSplitter = textSplitter;
        this.documents = new ArrayList<>();
        this.storedTexts = new ArrayList<>();
        this.embeddingModel = embeddingModel;
        this.storedEmbeddings = new ArrayList<>();
        this.chatClient = builder.build();
    }

    //ChatMemory-> three types of storage while implementing chat memory:
    //1. InMemoryChatMemory
    //2. JdbcChatMemoryRepository  (using here)
    //3. CassandraChatMemoryRepository
    //4. Neo4j ChatMemoryRepository

    //ChatMemory (Interface) -> Message Window Chat Memory (Implementation)


    public String extractText(MultipartFile file) throws IOException {
        try (InputStream inputStream = file.getInputStream()) {
            BodyContentHandler handler = new BodyContentHandler(10 * 1024 * 1024); //10 MB and  -1 = unlimited
            Metadata metadata = new Metadata();                                            //ETL Interfaces - DocumentReader, DocumentTransformer, DocumentWriter
//            metadata.set("source", file.getOriginalFilename());
//            metadata.set("timestamp", String.valueOf(System.currentTimeMillis()));       //Tika's Own Metadata - Not using as problems with filtering logic
            ParseContext context = new ParseContext();                                     //DocumentReader - Apache Tika
            AutoDetectParser parser = new AutoDetectParser();
            parser.parse(inputStream, handler, metadata, context);
            String extractedText = handler.toString();
            saveText(extractedText, file.getOriginalFilename());
            return extractedText;
        } catch (TikaException | SAXException e) {
            throw new IOException("Failed to parse file with Apache Tika", e);
        } catch (Exception e) {
            throw new IOException("Unexpected error during text extraction", e);
        }
    }

    //saveText:
    public void saveText(String text, String filename) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("source", filename);
        metadata.put("timestamp", System.currentTimeMillis());
        Document fullDoc = new Document(text, metadata);               //Creating Own Metadata

        //Chunk the document using custom splitter
        List<Document> chunks = textSplitter.splitCustomized(List.of(fullDoc));

        //Debug
        System.out.println("=== Chunking & Embedding ===");
        System.out.println("Original text length: " + text.length());
        System.out.println("Chunks created: " + chunks.size());

        //Embed and store each chunk
        for (Document chunk : chunks) {
            String chunkText = chunk.getText();
            float[] embedding = embeddingModel.embed(chunkText);

            //Debug(Chunk Text)
            System.out.println("Chunk preview: " + chunkText.substring(0, Math.min(200, chunkText.length())) + "...");
            storedTexts.add(chunkText);
            storedEmbeddings.add(embedding);
            documents.add(chunk);
        }

        //Store all chunks in vector store(pgvector
        vectorStore.add(chunks);                                         //DocumentWriter-not used
    }

    //Retrieve similar chunks for a given question/query
//    public List<Document> similaritySearch(String userQuestion) {
//        return vectorStore.similaritySearch(SearchRequest.builder()
//                .query(userQuestion)
//                .topK(5)                            //Number of similar chunks to retrieve
//                .similarityThreshold(0.75)
//                .build()
//        );
//    }

    public String similaritySearchAnswer(String question, String conversationId) {
//        String userPrompt = buildUserPrompt(question);

        chatMemory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(6)
                .build();//to use jdbc memory

        chatMemory.add(conversationId, new UserMessage(question));
        // Send to the LLM using system prompt + user prompt(question)
        String response = chatClient.prompt()
                .system(systemPrompt)
                .user(question)
//                .advisors(SimpleLoggerAdvisor.builder().build(), QuestionAnswerAdvisor.builder(vectorStore).build(), MessageChatMemoryAdvisor.builder(chatMemory).build()) //Doesn't add any prompt
                .advisors(SimpleLoggerAdvisor.builder().build(), QuestionAnswerAdvisor.builder(vectorStore).searchRequest(SearchRequest.builder().filterExpression("source == 'AI.pdf'").build()).order(1).build()
                        ,VectorStoreChatMemoryAdvisor.builder(vectorStore).order(0).build())    //adds prompt
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
//              .advisors(SimpleLoggerAdvisor.builder().build(), QuestionAnswerAdvisor.builder(vectorStore).build(), VectorStoreChatMemoryAdvisor.builder(vectorStore).build())
                //This uses VectorStore to store Long Term Memory
                .call()
                .content();

        //Removes <think>...</think> block
        response = response.replaceAll("(?s)<think>.*?</think>\\s*", "").trim();
        chatMemory.add(conversationId, new AssistantMessage(response));


        return response;
    }


//    public String buildUserPrompt(String userQuestion) {
//        List<Document> similarDocs = similaritySearch(userQuestion);
//
//        StringBuilder promptBuilder = new StringBuilder();
//        promptBuilder.append("[Context]:\n");
//
//        for (int i = 0; i < similarDocs.size(); i++) {
//            Document doc = similarDocs.get(i);
//            promptBuilder
//                    .append("Chunk ")
//                    .append(i + 1)
//                    .append(": ")
//                    .append(doc.getText().trim())
//                    .append("\n\n");
//        }
//
//        promptBuilder.append("[Question]: ").append(userQuestion).append("\n");
//        promptBuilder.append("Answer: ");
//
//        return promptBuilder.toString();
//    }


//    public List<String> getAllTexts() {
//        return storedTexts;
//    }
//
//    public List<float[]> getAllEmbeddings() {
//        return storedEmbeddings;
//
//    }
//    public void addToPGVector(){
//        vectorStore.
//    }
}
