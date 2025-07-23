import ir.Module;
import ir.value.Value;
import ir.value.constant.ConstArray;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;
import ir.value.constant.GlobalVariable;
import ir.value.function.Function;
import ir.value.instruction.terminator.ReturnInst;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class RiscVAssemblyCode {
    private final Module module;
    private final Path outputFile;
    StringBuilder text=new StringBuilder();
    StringBuilder rodata=new StringBuilder();
    StringBuilder data=new StringBuilder();
    StringBuilder bss=new StringBuilder();
    public RiscVAssemblyCode(Module module, Path outputFile) {
        this.module = module;
        this.outputFile = outputFile;
        rodata.append(".section .rodata\n");
        data.append(".section .data\n");
    }

    public Module getModule() {
        return module;
    }

    //    忽略全局单值常量，将其当做一个立即数来处理,其余全局变量常量则需要在对应的段中声明
    public void globalIdent(GlobalVariable globalVariable,boolean isConstant){
//        Value contain=globalVariable.getOperand(0);
//        if(contain instanceof ConstArray array){
//
//        }
//        else if(!isConstant){
//            if(contain instanceof ConstantInt constantInt){
//
//            }
//            else if(contain instanceof ConstantFloat constantFloat){
//
//            }
//            else{
//                throw new IllegalArgumentException("检查全局标识符的赋值");
//            }
//        }
    }

    //初始化最基础的text信息
    public void initTextBasicAsmCode(PrintWriter printWriter){
        printWriter.println(".section .text");
        printWriter.println(".attribute arch, \"rv64i2p0_m2p0_a2p0_f2p0_d2p0_c2p0\"");
        printWriter.println(".attribute unaligned_access, 0");
        printWriter.println(".extern starttime, stoptime");
        printWriter.println(".attribute stack_align, 16");
    }

    //如果主函数的返回值是一个整数，那么直接返回
    public boolean checkIfCanReturnDirectly(PrintWriter printWriter){
        Function mainFunc=module.getMainFunction();
        ReturnInst end=(ReturnInst) mainFunc.endBlock.getTerminator();
        Value returnV=end.getOperand(0);
        //当main函数没有调用其他函数、没有使用全局变量且返回值是一个常量的时候，可以直接返回结果（全局常量数组暂时还没做到，后续等待优化）
        if(mainFunc.isLeaf()&&!mainFunc.isUseGlobalVar()&&returnV instanceof ConstantInt constantInt){
            initTextBasicAsmCode(printWriter);
            printWriter.println(".global main");
            printWriter.println("main:");
            printWriter.println("li a0,"+constantInt.getValue());
            printWriter.println("ret");
            return true;
        }
        return false;
    }
    public void asmGenerate(boolean optimize){
        try(OutputStream outputStream=Files.newOutputStream(outputFile);
            PrintWriter printWriter=new PrintWriter(outputStream)){
            if(checkIfCanReturnDirectly(printWriter)){
                return;
            }
//            globalIdentAsmCode(module.getGlobalValuesOrder());

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void globalIdentAsmCode(ArrayList<Value> globalValuesOrder){
        for(Value value:globalValuesOrder){
            if(value instanceof GlobalVariable globalVariable){
                globalIdent(globalVariable,globalVariable.isConstant());
            }
        }
    }
}
