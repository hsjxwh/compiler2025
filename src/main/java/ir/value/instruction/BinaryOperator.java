package ir.value.instruction;

import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.instruction.store.LoadInst;

//二元操作指令类
public class BinaryOperator extends Instruction{
    BinaryOperator(LLVMType resultTy, int opType, Value leftValue, Value rightValue,String name,Instruction insertBefore) {
        super(resultTy,opType,2,insertBefore);
        setOperandForBinaryOperator(leftValue,rightValue);
        setName(name);

    }

    BinaryOperator(LLVMType resultTy, int opType, Value leftValue, Value rightValue, String name, BasicBlock insertAtEnd) {
        super(resultTy,opType,2,insertAtEnd);
        setOperandForBinaryOperator(leftValue,rightValue);
        setName(name);
    }

    //创造二元操作指令方法
    public static BinaryOperator create(int opType,Value value1,Value value2,String name,Instruction destination) {
        if(value1.getType()!=value2.getType()) {
            throw new IllegalArgumentException("不能对两个不同的类型进行运算");
        }
        return new BinaryOperator(value1.getType(),opType,value1,value2,name,destination);
    }

    public static BinaryOperator create(int opType,Value value1,Value value2,String name,BasicBlock insertAtEnd) {
        if(value1.getType()!=value2.getType()) {
            throw new IllegalArgumentException("不能对两个不同的类型进行运算");
        }
        return new BinaryOperator(value1.getType(),opType,value1,value2,name,insertAtEnd);
    }

    @Override
    public String printInform(){
        Value left=getOperand(0);
        Value right=getOperand(1);
        if((left instanceof LoadInst||left instanceof PHINode)&&(right instanceof LoadInst||right instanceof PHINode)) {
            return "%"+getName()+" = "+ Opcode.getOperate(getOpcode())+" "+left.getType().printInform()+" %"+left.getName()+", %"+right.getName();
        }
        else if(left instanceof LoadInst||left instanceof PHINode) {
            return "%"+getName()+" = "+ Opcode.getOperate(getOpcode())+" "+left.getType().printInform()+" %"+left.getName()+", "+right.printInform();
        }
        else if(right instanceof LoadInst||right instanceof PHINode) {
            return "%"+getName()+" = "+ Opcode.getOperate(getOpcode())+" "+left.getType().printInform()+" "+left.printInform()+", %"+right.getName();
        }
        else {
            return "%"+getName()+" = "+ Opcode.getOperate(getOpcode())+" "+left.getType().printInform()+" "+left.printInform()+", "+right.printInform();
        }
    }
}
