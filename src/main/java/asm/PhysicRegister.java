package asm;
//物理寄存器的编号
public class PhysicRegister extends Operand{
    //寄存器身份
    int id;

    public PhysicRegister(int id){
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }
}
