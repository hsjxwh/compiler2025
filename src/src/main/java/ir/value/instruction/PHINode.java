package ir.value.instruction;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.store.LoadInst;

public class PHINode extends Instruction{
    /*
        第二个参数num是预期输入值的数量
        调用父类的构造函数的时候，操作数数量参数的位置传0的原因是phi节点不在构造函数增加来源，而是调用方法添加
    */
    int reservedSpace;
    PHINode(LLVMType type,String name,Instruction insertBefore) {
        super(type, Opcode.PHI,4,insertBefore);
        setName(name);
    }

    PHINode(LLVMType type,String name,BasicBlock insertAtEnd) {
        super(type,Opcode.PHI,4,insertAtEnd);
        setName(name);
    }

    //加入值来源，当控制流从block来的时候，phi的结果是value
    public void addIncoming(Value value, BasicBlock block) {
        initOperand(block,value);
    }

    //获取来源个数
    public int sourceNum(){
        return numberUseOperate/2;
    }

    public static PHINode create(LLVMType type,String name,Instruction insertBefore) {
        return new PHINode(type,name,insertBefore);
    }

    public static PHINode create(LLVMType type,String name,BasicBlock insertAtEnd) {
        return new PHINode(type,name,insertAtEnd);
    }

    @Override
    public String printInform() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("%").append(getName()).append(" =  phi ").append(getType().printInform()).append(" ");
        Value[] values=getOperandValuesList();
        for(int i=0;i<numberUseOperate;i+=2){
            Value value=values[i+1];
            stringBuilder.append(" [ %").append(values[i].getName()).append(", ");
            if(value instanceof Instruction)
                stringBuilder.append("%").append(value.getName());
            else
                stringBuilder.append(value.printInform());
            stringBuilder.append(" ]");
            if(i!=values.length-2)
                stringBuilder.append(", ");
        }
        return stringBuilder.toString();
    }
}
