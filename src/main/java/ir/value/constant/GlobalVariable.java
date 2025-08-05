package ir.value.constant;

import asm.Label;
import ir.Module;
import ir.identity.Linkage;
import ir.identity.ValueType;
import ir.type.LLVMType;
import ir.type.PointerType;

//全局变量全局常量
public class GlobalVariable extends GlobalValue{
    //内容是否可变
    boolean isConstantGlobal;
    //对齐方式
    private int alignment;
    String section;
    public int elementCount=0;
    Label label;
    //存储当前全局标识符的虚拟寄存器的函数名字，每次进入新函数的时候检测到不属于当前函数获取的虚拟寄存器则更新
    public String funcName;

    //默认插入到模块全局变/常量队列末尾
    public GlobalVariable(Module module,LLVMType type,boolean constant,Constant initial,String name) {
        super(type, ValueType.GlobalVariableVal,1, Linkage.ExternalLinkage,name);
        if(initial!=null){
            init(constant,initial);
        }
        else{
            section=".bss";
            alignment=type.getAlignment();
        }
        module.addGlobalVariable(name,this);
        this.parent=module;
    }

    //插入到全局变/常量队列指定位置
    public GlobalVariable(Module module,LLVMType type,boolean constant,Constant initial,String name,GlobalVariable before) {
        super(type, ValueType.GlobalVariableVal,1, Linkage.ExternalLinkage,name);
        if(initial!=null){
            init(constant,initial);
        }
        else{
            section=".bss";
            alignment=type.getAlignment();
        }
        parent=module;
        if(before != null) {
            module.addBeforeAddGlobalVariable(name,this,before);
        }
        else {
            parent.addGlobalVariable(name,this);
        }
    }

    private void init(boolean constant,Constant initial){
        isConstantGlobal = constant;
        if(type.isFunctionTyType()|| !PointerType.isValidElementType(type))
            throw new IllegalArgumentException("全局标识符"+name+"类型不合法");
        if(initial.getType()!=(((PointerType)type).getPointType()))
            throw new IllegalArgumentException("初始化赋值类型应该一致");
        initOperand(initial,0);
        alignment=type.getAlignment();
        this.section=constant?".rodata":".data";
    }

    @Override
    public boolean isConstant() {
        return isConstantGlobal;
    }

    public int getAlignment() {
        return alignment;
    }

    public Label getLabel() {
        return label;
    }

    public void setLabel(Label label) {
        this.label = label;
    }

    @Override
    public int getDataSize() {
        return 8;
    }

    @Override
    public String printInform() {
        StringBuilder stringBuilder=new StringBuilder();
        stringBuilder.append("@").append(name).append(" = ");
        if(isConstantGlobal)
            stringBuilder.append("constant ");
        else
            stringBuilder.append("global ");
        stringBuilder.append(valueType.printInform()).append(" ");
        System.out.print(stringBuilder);
        stringBuilder.setLength(0);
        valueType.printInform();
        if(section.equals(".bss")){
            stringBuilder.append("->.bss");
        }
        else
            stringBuilder.append(getOperand(0).printInform());
        stringBuilder.append(", ");
        stringBuilder.append("align ").append(valueType.getAlignment());
        System.out.println(stringBuilder);
        return null;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }
}
