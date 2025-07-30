package asm;

import ir.value.constant.Constant;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;

//立即数类
public class Imm extends Operand{
    int iValue;
    float fValue;
    //0为整数。1为浮点数
    int type;
    //修饰符，比如取立即数高20位的时候使用%hi
    String modifier;
    //对应的ir类
    Constant constant;
    public Imm(Constant constant)
    {
        if(constant instanceof ConstantInt constantInt){
            iValue=constantInt.getValue();
            type=0;
        }
        else{
            fValue=((ConstantFloat)constant).getValue();
            type=1;
        }
    }

    public Imm(int iValue){
        this.iValue=iValue;
        type=0;
    }

    public Imm(Constant constant,String modifier){
        if(constant instanceof ConstantInt constantInt){
            iValue=constantInt.getValue();
            type=0;
        }
        else{
            fValue=((ConstantFloat)constant).getValue();
            type=1;
        }
        this.modifier=modifier;
    }

    public int getType() {
        return type;
    }

    public Constant getConstant() {
        return constant;
    }

    public void setConstant(Constant constant) {
        this.constant = constant;
    }
}
