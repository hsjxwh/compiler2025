package test;

import antlr.generate.CompilerLexer;
import org.antlr.v4.runtime.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class TestLexer {
    public static void main(String []args) throws IOException {
        String input;
        CompilerLexer lexer;
        input= Files.readString(Path.of("src/LexerCodeText.txt"));
        CharStream stream = CharStreams.fromString(input);
        CompilerLexer myLexer = new CompilerLexer(stream);
        CommonTokenStream  tokenStream = new CommonTokenStream(myLexer);
        tokenStream.fill();
        for(Token token : tokenStream.getTokens()) {
            String tokenName = CompilerLexer.VOCABULARY.getSymbolicName(token.getType());
            String tokenText = token.getText();
            System.out.println(tokenName+": "+tokenText);
        }

    }
}
