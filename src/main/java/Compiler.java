import AntlrGenerate.CompilerLexer;
import AntlrGenerate.CompilerParser;
import AntlrGenerate.CompilerVisitor;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;
import table.SymbolTable;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Compiler {
    public static void main(String[] args) {
        String inputFile=null;
        String outputFile=null;
        boolean generateRISCV=false;
        for(int i=0;i<args.length;) {
            switch (args[i]){
                case "-S":
                    generateRISCV=true;
                    i++;
                    break;
                case "-o":
                    outputFile=args[i+1];
                    i+=2;
                    break;
                case "-O1":
                    outputFile=args[i+1];
                    i+=2;
                    break;
                default:
                    if(args[i].endsWith(".sy")) {
                        inputFile=args[i];
                        i++;
                    }
            }
        }
        compile(inputFile, outputFile, generateRISCV);
    }
    public static void compile(String inputFile, String outputFile, boolean generateRISCV) {
        Path inPath= Paths.get(inputFile);
        Path outPath= Paths.get(outputFile);
        try {
            InputStream inputStream= Files.newInputStream(inPath);
            CharStream charStream = CharStreams.fromStream(inputStream);
            Lexer lexer = new CompilerLexer(charStream);
            CommonTokenStream commonTokenStream = new CommonTokenStream(lexer);
            CompilerParser parser = new CompilerParser(commonTokenStream);
            ParseTree tree=parser.prog();
            SymbolTable symbolTable=new SymbolTable();
            SemanticAnalysis semanticAnalysis=new SemanticAnalysis(symbolTable);
            semanticAnalysis.visit(tree);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }
}