package asm;

import ir.type.*;
import ir.value.function.Function;

import java.io.PrintWriter;
import java.util.HashSet;

//函数
public class MachineFunction {
    //有新的虚拟寄存器的时候，虚拟寄存器的id
    int virRegister=0;
    MachineBasicBlock entry;
    //函数的栈帧的大小
    int stackSize=0;
    //当前函数使用的保护寄存器的编号
    HashSet<Integer> protectedRegisters=new HashSet<>();
    //函数需要保护调用者的保护寄存器和特殊寄存器的信息，但是未分配寄存器前只知道要保护sp,fp,ra，因此分配完之后可能需要插入将其内容保护到栈中的指令，因此需要记录保存旧栈帧的指令updateFp
    //  restoreFp指的是将当前栈帧恢复成被调用者栈帧指令的指令，恢复保存寄存器的内容的指令需要插入在restoreFp之前
    MachineInstruction updateFp;
    MachineInstruction restoreFp;
    public boolean hasReturn=false;
    public int returnType=-1;
    String name;
    //某个调用的函数的浮点参数的个数和整型参数的个数
    public static int fRegisterNum=0;
    public static int iRegisterNum=0;
    //当前函数中分配的局部数组的所用栈空间的大小
    public int allocSize=0;
    MachineFunction(String name) {
        this.name=name;
    }

    //获取虚拟寄存器编号并更新
    public int getVirRegister() {
        return virRegister++;
    }

    public String getName() {
        return name;
    }

    public int getStackSize() {
        return stackSize;
    }

    public MachineBasicBlock getEntry() {
        return entry;
    }

    public void setStackSize(int stackSize) {
        this.stackSize = stackSize;
    }

    public void setEntry(MachineBasicBlock entry) {
        this.entry = entry;
    }

    public HashSet<Integer> getProtectedRegisters() {
        return protectedRegisters;
    }

    public MachineInstruction getUpdateFp() {
        return updateFp;
    }

    public void setUpdateFp(MachineInstruction updateFp) {
        this.updateFp = updateFp;
    }

    public MachineInstruction getRestoreFp() {
        return restoreFp;
    }

    public void setRestoreFp(MachineInstruction restoreFp) {
        this.restoreFp = restoreFp;
    }

    //初始化当前函数使用
    public void initUseARegisterSize(Function function){
        FunctionType functionType=((FunctionType)((PointerType)function.getType()).getPointType());
        LLVMType[] type=functionType.getAllType();
        for(int i=1;i<type.length;i++){
            LLVMType argType=type[i];
            if(argType instanceof FloatType){
                fRegisterNum=Math.min(7,fRegisterNum+1);
            }
            else{
                iRegisterNum=Math.min(7,iRegisterNum+1);
            }
        }
        if(type[0] instanceof IntegerType){
            hasReturn=true;
            returnType=0;
        }
        else if(type[0] instanceof FloatType){
            hasReturn=true;
            returnType=1;
        }
    }

    public int getFRegisterNum() {
        return fRegisterNum;
    }

    public int getIRegisterNum() {
        return iRegisterNum;
    }

    //打印信息到目标文件
    public void printToFile(PrintWriter writer) {
        MachineBasicBlock block=entry;
        while(block!=null){
            writer.println(block.getName()+":");
            block.printToFile(writer);
            block=block.nextBlock;
        }
    }

    //增加使用的保护寄存器
    public void setProtectedRegisters(int num) {
        if(protectedRegisters==null)
            protectedRegisters=new HashSet<>();
        protectedRegisters.add(num);
    }
}
