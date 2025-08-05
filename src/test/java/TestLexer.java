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
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import ir.*;

public class TestLexer {
    public static void main(String []args) throws IOException {
        try {
            String filePath="E:\\compiler\\测试用例\\2025\\functional\\functional_recover\\functional\\38_op_priority4.sy";
            Path path = Paths.get(filePath);
            InputStream inputStream= Files.newInputStream(path);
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
            Module module=new Module("Compiler2025-gogogo",llvmContext);
            GlobalStore.irBuilder=irBuilder;
            MiddleCodeGenerate middleCodeGenerate=new MiddleCodeGenerate(module,llvmContext,irBuilder,symbolTable,16);
            middleCodeGenerate.visit(tree);
            module.printInform();
            SimplifyPhi.simplify(module);
            System.out.println("优化phi");
            module.printInform();
            Path outPath= Paths.get("E:\\ideaTry\\Compiler2025-gogogo\\src\\test\\java\\test.s");
            RiscVAssemblyCode riscVAssemblyCode=new RiscVAssemblyCode(module,outPath);
            riscVAssemblyCode.asmGenerate(true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
