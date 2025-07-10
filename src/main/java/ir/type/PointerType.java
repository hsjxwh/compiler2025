package ir.type;


import ir.LLVMContext;
import ir.identity.LLVMTypesEN;

//表示某个类型的地址注意抽象概念
public class PointerType extends LLVMType {
    private final LLVMType pointType;
    private final int addressSpace=0;
    private PointerType(LLVMContext context,LLVMType pointType) {
        super(context, LLVMTypesEN.PointerType);
        this.pointType = pointType;
        setAlignment(8);
        setBitNum(64);
    }

    public LLVMType getPointType() {
        return pointType;
    }

    public String toString() {
        return "ptr<" + pointType.toString() + ">";
    }

    public static PointerType get(LLVMType type) {
        if(type==null)
            throw new IllegalArgumentException("不能将指针指向一个null类型");
        if(!isValidElementType(type))
            throw new IllegalArgumentException("指针指向的类型不合法");
        return new PointerType(type.llvmContext,type);
    }

    //判断是否合法
    public static boolean isValidElementType(LLVMType elementType) {
        return !elementType.isVoid()&&!elementType.isLabel();
    }

    public int getSourceBitNum() {
        return pointType.getBitNum();
    }

    public int getSourceAlignment() {
        return pointType.getAlignment();
    }

    @Override
    public String printInform() {
        return pointType.printInform()+"*";
    }
}
