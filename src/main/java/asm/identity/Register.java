package asm.identity;

import asm.MachineFunction;
import asm.MachineInstruction;
import asm.Operand;

//当前结构中，t6、f10和f11都用来专门从栈中取数据运算
public final class Register {
    //0-31整数寄存器，32-63浮点寄存器
    public static final int zero=0,//硬连线零寄存器
            ra=1,//返回地址寄存器
            sp=2,//栈指针
            gp=3,//全局指针
            tp=4,//线程指针
            //临时寄存器0-2
            t0=5,
            t1=6,
            t2=7,
            fp=8,//保护寄存器0，也叫做帧指针
            s1=9,//保护寄存器1
            //参数寄存器起0-7，其中参数寄存器0和1也是返回值寄存器
            a0=10,
            a1=11,
            a2=12,
            a3=13,
            a4=14,
            a5=15,
            a6=16,
            a7=17,
            //保护寄存器2-11
            s2=18,
            s3=19,
            s4=20,
            s5=21,
            s6=22,
            s7=23,
            s8=24,
            s9=25,
            s10=26,
            s11=27,
            //临时寄存器3-6
            t3=28,
            t4=29,
            t5=30,
            t6=31,
            //浮点寄存器编码
            //临时寄存器0-7
            ft0=32,
            ft1=33,
            ft2=34,
            ft3=35,
            ft4=36,
            ft5=37,
            ft6=38,
            ft7=39,
            //保护寄存器0-1
            fs0=40,
            fs1=41,
            //参数寄存器起0-7，其中参数寄存器0和1也是返回值寄存器
            fa0=42,
            fa1=43,
            fa2=44,
            fa3=45,
            fa4=46,
            fa5=47,
            fa6=48,
            fa7=49,
            //保护寄存器2-11
            fs2=50,
            fs3=51,
            fs4=52,
            fs5=53,
            fs6=54,
            fs7=55,
            fs8=56,
            fs9=57,
            fs10=58,
            fs11=59,
            //临时寄存器8-11
            ft8=60,
            ft9=61,
            ft10=62,
            ft11=63
            ;

    //整型寄存器
    public static boolean isInteger(int type){
        return type>=zero&&type<=t6;
    }

    //浮点寄存器
    public static boolean isFloat(int type){
        return type>t6&&type<=ft11;
    }

    //所用空间是否是栈空间，否则是寄存器,不加入sp是因为step2只需要调整fp+偏移为基址的栈空间
    public static boolean isStack(int type){
        return type==fp;
    }

    public static String getName(int id){
        return switch (id){
            case zero -> "zero";
            case ra -> "ra";
            case sp -> "sp";
            case gp -> "gp";
            case tp -> "tp";
            case t0 -> "t0";
            case t1 -> "t1";
            case t2 -> "t2";
            case fp -> "fp";
            case s1 -> "s1";
            case a0 -> "a0";
            case a1 -> "a1";
            case a2 -> "a2";
            case a3 -> "a3";
            case a4->"a4";
            case a5 -> "a5";
            case a6 -> "a6";
            case a7 -> "a7";
            case s2 -> "s2";
            case s3 -> "s3";
            case s4->"s4";
            case s5 -> "s5";
            case s6 -> "s6";
            case s7 -> "s7";
            case s8 -> "s8";
            case s9 -> "s9";
            case s10 -> "s10";
            case s11 -> "s11";
            case t3 -> "t3";
            case t4 -> "t4";
            case t5 -> "t5";
            case t6 -> "t6";
            case ft0 -> "ft0";
            case ft1 -> "ft1";
            case ft2 -> "ft2";
            case ft3 -> "ft3";
            case ft4 -> "ft4";
            case ft5 -> "ft5";
            case ft6 -> "ft6";
            case ft7 -> "ft7";
            case fs0 -> "fs0";
            case fs1 -> "fs1";
            case fa0 -> "fa0";
            case fa1 -> "fa1";
            case fa2 -> "fa2";
            case fa3 -> "fa3";
            case fa4 -> "fa4";
            case fa5 -> "fa5";
            case fa6 -> "fa6";
            case fa7 -> "fa7";
            case fs2 -> "fs2";
            case fs3 -> "fs3";
            case fs4 -> "fs4";
            case fs5 -> "fs5";
            case fs6 -> "fs6";
            case fs7 -> "fs7";
            case fs8 -> "fs8";
            case fs9->"fs9";
            case fs10 -> "fs10";
            case fs11 -> "fs11";
            case ft8 -> "ft8";
            case ft9 -> "ft9";
            case ft10 -> "ft10";
            case ft11 -> "ft11";
            default -> throw new IllegalStateException("Unexpected value: " + id);
        };
    }

    //不是有特定作用的寄存器才能拿来存普通数据，特定作用如ra存返回地址
    public static boolean canUse(int id, MachineFunction function){
        boolean res=!(id==ra||id==sp||id==fp||id==gp||id==tp||id==zero);
        if(!res)
            return false;
        if(function.hasReturn){
            if(function.returnType==0)
                res=!(id==Register.a0);
            else
                res=!(id==Register.fa0);
        }
        if(!res)
            return false;
        for(int i=function.returnType==0?1:0,len=function.getIRegisterNum();i<len;i++){
            if(Register.a0+i==id)
                return false;
        }
        for(int i=function.returnType==1?1:0,len=function.getFRegisterNum();i<len;i++){
            if(Register.fa0+i==id)
                return false;
        }
        return true;
    }
}
