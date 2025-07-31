import asm.AsmGenerate;
import asm.MachineFunction;
import ir.Module;
import ir.type.ArrayType;
import ir.type.IntegerType;
import ir.type.LLVMType;
import ir.value.Value;
import ir.value.constant.*;
import ir.value.function.Function;
import ir.value.instruction.terminator.ReturnInst;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;

public class RiscVAssemblyCode {
    private final Module module;
    private final Path outputFile;
    public static StringBuilder rodata;
    StringBuilder data;
    StringBuilder bss;
    MachineFunction head=null;
    public RiscVAssemblyCode(Module module, Path outputFile) {
        this.module = module;
        this.outputFile = outputFile;
    }

    public Module getModule() {
        return module;
    }

    //初始化全局数组或者全常量数组
    public void globalOrFinalArrayAsm(ConstArray array,StringBuilder stringBuilder) {
        LLVMType type=((ArrayType) array.getType()).getContainedType();
        if(type instanceof ArrayType){
            for(int i=0;i<array.numberUseOperate;i++){
                globalOrFinalArrayAsm((ConstArray)array.getOperand(i),stringBuilder);
            }
        }
        else{
            stringBuilder.append(type instanceof IntegerType?".word":".float");
            for(int i=0,len=array.numberUseOperate;i<len;i++){
                globalOrFinalArrayElementAsm((Constant) array.getOperand(i),stringBuilder);
                if(i!=len-1)
                    stringBuilder.append(",");
                else
                    stringBuilder.append("\n");
            }
        }
    }

    //初始化全局数组或者常量数组的元素
    public void globalOrFinalArrayElementAsm(Constant constant, StringBuilder stringBuilder){
        if(constant instanceof ConstantInt constantInt){
            stringBuilder.append(constantInt.getValue());
        }
        else if(constant instanceof ConstantFloat constantFloat){
            stringBuilder.append(constantFloat.getValue());
        }
        else
            throw new IllegalArgumentException("检查数组的赋值类型");
    }

    //    忽略全局单值常量，将其当做一个立即数来处理,其余全局变量常量则需要在对应的段中声明
    public void globalIdent(GlobalVariable globalVariable,String section) {
        String name=globalVariable.getName();
        //没存储值代表是全零的大数组，放在bss段
        if(globalVariable.getOperand(0)==null){
            if(bss==null){
                bss=new StringBuilder();
                bss.append(".section .bss\n");
            }
            bss.append(".global ").append(name).append("\n");
            bss.append(".align ").append(globalVariable.getType().getAsmAlignment()).append("\n");
            bss.append(name).append(":\n");
            int size=globalVariable.getAlignment()*globalVariable.elementCount;
            bss.append("    .space ").append(size).append("\n");
            bss.append("    .size ").append(size).append("\n");
            return;
        }
        StringBuilder stringBuilder=null;
        Value contain=globalVariable.getOperand(0);
        if(section.equals(".rodata")){
            if(rodata==null){
                rodata=new StringBuilder();
                rodata.append(".section .rodata\n");
                stringBuilder=rodata;
            }
        }
        else{
            if(data==null){
                data=new StringBuilder();
                data.append(".section .data\n");
                stringBuilder=data;
            }
        }
        stringBuilder.append(".global ").append(name).append("\n");
        stringBuilder.append(".align ").append(globalVariable.getType().getAsmAlignment()).append("\n");
        stringBuilder.append(name).append(":\n");
        switch (contain) {
            case ConstArray array -> {
                globalOrFinalArrayAsm(array, stringBuilder);
                stringBuilder.append("  .size ").append(name).append(",").append(globalVariable.getAlignment() * globalVariable.elementCount).append("\n");
            }
            case ConstantInt constantInt ->
                    stringBuilder.append("  .word ").append(constantInt.getValue()).append("\n");
            case ConstantFloat constantFloat ->
                    stringBuilder.append(".float ").append(constantFloat.getValue()).append("\n");
            case null, default -> throw new IllegalArgumentException("标识符的内容不合法，检查中间代码 ");
        }
    }

    //生成各个函数的汇编代码
    public void funcAsmGenerate(PrintWriter printWriter,boolean optimize){
        ArrayList<Function> functions=module.getFunctionsOrder();
        for(Function irFunction:functions){
            String name=irFunction.getName();
            printWriter.println(".global "+name);
            printWriter.println(name+":");
            if(optimize&&checkIfCanReturnDirectly(irFunction,printWriter)){
                continue;
            }
            AsmGenerate asmGenerate=new AsmGenerate(optimize);
            MachineFunction function=asmGenerate.generateFuncAsm(irFunction);
            function.printToFile(printWriter);
            if(head==null)
                head=function;
        }
    }

    //初始化最基础的text信息
    public static void initTextBasicAsmCode(PrintWriter printWriter){
        printWriter.println(".section .text");
        printWriter.println(".attribute arch, \"rv64i2p0_m2p0_a2p0_f2p0_d2p0_c2p0\"");
        printWriter.println(".attribute unaligned_access, 0");
        printWriter.println(".attribute stack_align, 16");
    }

    //如果函数的返回值是一个常量，那么直接返回
    public boolean checkIfCanReturnDirectly(Function function,PrintWriter printWriter){
        ReturnInst end=(ReturnInst) function.endBlock.getTerminator();
        Value returnV=end.getOperand(0);
        //当main函数没有调用其他函数、没有使用全局变量、函数无参且返回值是一个常量的时候，可以直接返回结果（全局常量数组暂时还没做到，后续等待优化）,isUseGlobalVar代表使用过全局变量
        if(function.isLeaf()&&!function.isUseGlobalVar()&&function.getNumArgs()==0&&(returnV instanceof ConstantInt||returnV instanceof ConstantFloat)){
            printWriter.println("addi sp,sp,-16");
            printWriter.println("sd fp,8(sp)");
            printWriter.println("addi fp,sp,16");
            if(returnV instanceof ConstantInt constantInt)
                printWriter.println("li a0,"+constantInt.getValue());
            else
                printWriter.println("li fa0"+((ConstantFloat)returnV).getValue());
            printWriter.println("ld fp,8(sp)");
            printWriter.println("ret");
            return true;
        }
        return false;
    }


    public void asmGenerate(boolean optimize){
        try(OutputStream outputStream=Files.newOutputStream(outputFile);
            PrintWriter printWriter=new PrintWriter(outputStream)){
//            if(optimize)
//                printWriter.println(".extern _sysy_starttime, _sysy_stoptime");
            HashSet<String> libFunc=module.getLibFunctions();
            for(String libFuncName:libFunc){
                printWriter.println(".extern "+libFuncName);
            }
            globalIdentAsmCode(module.getGlobalValuesOrder());
            if(rodata!=null){
                printWriter.println(rodata);
                rodata=null;
            }
            if(data!=null){
                printWriter.println(data);
                data=null;
            }
            if(bss!=null){
                printWriter.println(bss);
                bss=null;
            }
            initTextBasicAsmCode(printWriter);
            funcAsmGenerate(printWriter,optimize);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void globalIdentAsmCode(ArrayList<Value> globalValuesOrder){
        for(Value value:globalValuesOrder){
            if(value instanceof GlobalVariable globalVariable){
                globalIdent(globalVariable,globalVariable.getSection());
            }
        }
    }
}
