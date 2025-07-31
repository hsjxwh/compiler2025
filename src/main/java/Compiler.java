
import generate.CompilerLexer;
import generate.CompilerParser;
import ir.GlobalStore;
import ir.IRBuilder;
import ir.LLVMContext;
import ir.Module;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.tree.ParseTree;
import table.SymbolTable;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Compiler {
    public static void main(String[] args) {
//        try {
//            String filePath="E:\\compiler\\测试用例\\2025\\functional\\functional_recover\\h_functional\\06_func_name.sy";
//            Path path = Paths.get(filePath);
//            InputStream inputStream= Files.newInputStream(path);
//            CharStream charStream = CharStreams.fromStream(inputStream);
//            Lexer lexer = new CompilerLexer(charStream);
//            CommonTokenStream commonTokenStream = new CommonTokenStream(lexer);
//            CompilerParser parser = new CompilerParser(commonTokenStream);
//            ParseTree tree=parser.prog();
//            SymbolTable symbolTable=new SymbolTable();
//            GlobalStore.symbolTable=symbolTable;
//            SemanticAnalysis semanticAnalysis=new SemanticAnalysis(symbolTable);
//            semanticAnalysis.visit(tree);
//            LLVMContext llvmContext=new LLVMContext();
//            IRBuilder irBuilder=new IRBuilder(llvmContext);
//            Module module=new Module("Compiler2025-gogogo",llvmContext);
//            GlobalStore.irBuilder=irBuilder;
//            MiddleCodeGenerate middleCodeGenerate=new MiddleCodeGenerate(module,llvmContext,irBuilder,symbolTable,16);
//            middleCodeGenerate.visit(tree);
//            module.printInform();
//            Path outPath= Paths.get("E:\\ideaTry\\Compiler2025-gogogo\\src\\main\\java\\test.txt");
//            RiscVAssemblyCode riscVAssemblyCode=new RiscVAssemblyCode(module,outPath);
//            riscVAssemblyCode.asmGenerate(false);
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
        String inputFile=null;
        String outputFile=null;
        boolean optimize=false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-S":
                    break;
                case "-o":
                    if (i + 1 < args.length) {
                        outputFile = args[++i];
                    }
                    break;
                case "-O1":
                    optimize = true;
                    break;
                default:
                    if (args[i].endsWith(".sy")) {
                        inputFile = args[i];
                    }
            }
        }
        if (inputFile == null || outputFile == null){
            throw new IllegalArgumentException("获取文件错误");
        }
        compile(inputFile, outputFile, optimize);
    }
    public static void compile(String inputFile, String outputFile, boolean optimize) {
        Path inPath= Paths.get(inputFile);
        Path outPath= Paths.get(outputFile);
        Module module;
        try(InputStream inputStream= Files.newInputStream(inPath)) {
            CharStream charStream = CharStreams.fromStream(inputStream);
            Lexer lexer = new CompilerLexer(charStream);
            CommonTokenStream commonTokenStream = new CommonTokenStream(lexer);
            CompilerParser parser = new CompilerParser(commonTokenStream);
            ParseTree tree=parser.prog();
            SymbolTable symbolTable=new SymbolTable();
            GlobalStore.symbolTable=symbolTable;
            SemanticAnalysis semanticAnalysis=new SemanticAnalysis(symbolTable);
            semanticAnalysis.visit(tree);
            LLVMContext llvmContext=new LLVMContext();
            IRBuilder irBuilder=new IRBuilder(llvmContext);
            module=new Module("Compiler2025-gogogo",llvmContext);
            GlobalStore.irBuilder=irBuilder;
            MiddleCodeGenerate middleCodeGenerate=new MiddleCodeGenerate(module,llvmContext,irBuilder,symbolTable,16);
            middleCodeGenerate.visit(tree);
            lexer=null;
            commonTokenStream=null;
            parser=null;
            tree=null;
            RiscVAssemblyCode riscVAssemblyCode=new RiscVAssemblyCode(module,outPath);
            riscVAssemblyCode.asmGenerate(optimize);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        RiscVAssemblyCode riscVAssemblyCode=new RiscVAssemblyCode(module,outPath);
        riscVAssemblyCode.asmGenerate(optimize);
    }
}