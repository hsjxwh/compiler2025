.section .bss
.global a
.align 3
a:
    .space 16384
    .size 16384

.section .text
.global f1
f1:
.Lentry_f1:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	la t0,a
	li t6,4000
	sw t6,20(t0)
	li t6,3
	sw t6,16000(t0)
	li t6,7
	sw t6,16380(t0)
	lw t1,16380(t0)
	lw t2,8864(t0)
	addiw t3,t2,9
	sw t3,0(t4)
	add a1,a1,t5
	lw t5,20(t0)
	lw a2,0(a1)
	j .LendBlock_f1
.LendBlock_f1:
	mv a0,a2
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
.global main
main:
