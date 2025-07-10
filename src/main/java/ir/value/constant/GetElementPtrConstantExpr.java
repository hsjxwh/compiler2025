package ir.value.constant;

import ir.SmallVector;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.Value;
import ir.value.instruction.GetElementPtrInst;


//GEP类型指令，地址计算指令，在全局初始化等常量上下文中使用，索引必须是常量
//此类型用于编译时已知地址的计算
public class GetElementPtrConstantExpr extends ConstantExpr {
    //基指针指向的元素类型
    private LLVMType sourceType;
    //计算后指向的元素类型,非指针
    private LLVMType targetType;
    int address=0;
    /*
        LLVMType type：源操作数的基础元素类型
        Constant constant:基地址常量,PointerType类型
        LLVMType res:指令的结构类型实际上是一个PointerType类型,存的是基指针指向的类型
        也就是说res指向的类型是type
    */
    GetElementPtrConstantExpr(LLVMType type, Constant constant, SmallVector<Value> indices, LLVMType res){
        super(res, Opcode.GetElementPtr,mergeOperands(indices,constant));
        this.sourceType=type;
        this.targetType= GetElementPtrInst.getIndexedType(type,indices);
    }

    //获取操作数数组
    public static Value[] mergeOperands(SmallVector<Value> indices,Value basePointer) {
        if(!indices.isAllConst())
            throw new IllegalArgumentException("常量的指针，器所有操作数必须是整型");
        Value[] values=indices.initOtherValueArray(new Value[indices.getSize()+1],1);
        values[0]=basePointer;
        return values;
    }

    public LLVMType getSourceType() {
        return sourceType;
    }

    public LLVMType getTargetType() {
        return targetType;
    }
}
