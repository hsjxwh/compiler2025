package asm;

import java.io.PrintWriter;

//基本块
public class MachineBasicBlock{
    //当前块的第一条函数
    MachineInstruction firstInstruction;
    //最后一条指令
    MachineInstruction endInstruction;
    MachineBasicBlock preBlock;
    MachineBasicBlock nextBlock;
    MachineFunction parent;
    String name;
    //当前块中下一条指令的编号
    int instructionId=0;
    public MachineBasicBlock(MachineFunction function,String name){
        this.parent=function;
        this.name=name;
    }

    public int getInstructionId() {
        return instructionId++;
    }

    public MachineInstruction getFirstInstruction() {
        return firstInstruction;
    }

    public void setFirstInstruction(MachineInstruction firstInstruction) {
        this.firstInstruction = firstInstruction;
    }

    public MachineInstruction getEndInstruction() {
        return endInstruction;
    }

    public void setEndInstruction(MachineInstruction endInstruction) {
        this.endInstruction = endInstruction;
    }

    public String getName() {
        return name;
    }

    public MachineBasicBlock getPreBlock() {
        return preBlock;
    }

    public void setPreBlock(MachineBasicBlock preBlock) {
        this.preBlock = preBlock;
    }

    public MachineBasicBlock getNextBlock() {
        return nextBlock;
    }

    public void setNextBlock(MachineBasicBlock nextBlock) {
        this.nextBlock = nextBlock;
    }

    public void printToFile(PrintWriter writer) {
        MachineInstruction instruction=firstInstruction;
        while(instruction!=null){
            writer.println("\t"+instruction.printToFile());
            instruction=instruction.nextInstruction;
        }
    }
}
