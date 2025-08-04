package asm;
//物理寄存器的编号
public class PhysicRegister extends Operand{
    //寄存器身份
    int id;
    //保存当前物理寄存器内容的地方，用于函数调用
    VirtualRegister savePlace=null;
    public PhysicRegister(int id){
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public VirtualRegister getSavePlace() {
        return savePlace;
    }

    public void setSavePlace(VirtualRegister savePlace) {
        this.savePlace = savePlace;
    }
}
