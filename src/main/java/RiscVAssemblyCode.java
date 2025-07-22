import ir.Module;
import ir.type.ArrayType;
import ir.value.Value;
import ir.value.constant.ConstArray;
import ir.value.constant.GlobalVariable;
import tool.MyFunctionInterface;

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
    StringBuilder libFunc=new StringBuilder();
    public RiscVAssemblyCode(Module module, Path outputFile) {
        this.module = module;
        this.outputFile = outputFile;
        text.append(".section .text\n");
        text.append(".attribute arch, \"rv64i2p0_m2p0_a2p0_f2p0_d2p0_c2p0\"\n" +
                ".attribute unaligned_access, 0\n" +
                ".attribute stack_align, 16\n");
        text.append(".option pic\n");
        libFunc.append(".extern starttime, stoptime\n");
        rodata.append(".section .rodata\n");
        data.append(".section .data\n");
    }

    public Module getModule() {
        return module;
    }

    //忽略全局单值常量，将其当做一个立即数来处理
//    public void globalIdent(GlobalVariable globalVariable,boolean isConstant){
//        if(globalVariable.getValueType() instanceof ArrayType arrayType){
//
//        }
//        else if(!isConstant){
//
//        }
//    }

    public void asmGenerate(){
        try(OutputStream outputStream=Files.newOutputStream(outputFile)){
            outputStream.write(text.toString().getBytes());
            text.setLength(0);
            text.append(".global main\n");
            text.append("main:\n");
            text.append("addi sp,sp,-16\n");
            text.append("sd ra,8(sp)\n");
            text.append("sd fp,0(sp)\n");
            text.append("li a0,3\n");
            text.append("ld fp,0(sp)\n");
            text.append("ld ra,8(sp)\n");
            text.append("addi sp,sp,16\n");
            text.append("ret\n");
            outputStream.write(text.toString().getBytes());
            globalIdentAsmCode(module.getGlobalValuesOrder());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void globalIdentAsmCode(ArrayList<Value> globalValuesOrder){
//        for(Value value:globalValuesOrder){
//            if(value instanceof GlobalVariable globalVariable){
//                Value contain=globalVariable.getOperand(0);
//                if(globalVariable.isConstant()){
//
//                }
//                else{
//
//                }
//            }
//        }
    }
}
