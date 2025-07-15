package com.coditas.EmbeddingPDF.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MyTokenTextSplitter {

    public List<Document> splitDocuments(List<Document> documents) {
        TokenTextSplitter splitter = new TokenTextSplitter(); // default: 800 tokens
        return splitter.apply(documents);
    }

    public List<Document> splitCustomized(List<Document> documents) {
        TokenTextSplitter splitter = new TokenTextSplitter(
                512, 250, 10, 10000, true  //Rn, no support for overlapping in chunks in TokenTextSplitter
        );
        return splitter.apply(documents);
    }
}
/*defaultChunkSize: The target size of each text chunk in tokens (default: 800).

minChunkSizeChars: The minimum size of each text chunk in characters (default: 350).

minChunkLengthToEmbed: The minimum length of a chunk to be included (default: 5).

maxNumChunks: The maximum number of chunks to generate from a text (default: 10000).

keepSeparator: Whether to keep separators (like newlines) in the chunks (default: true).*/