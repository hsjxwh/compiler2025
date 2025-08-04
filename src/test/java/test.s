.section .data
.global a
.align 2
a:
  .word 3
.global b
.align 2
b:
  .word 5

.section .text
.global main
main:
.Lentry_main:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	la t0,b
	lw t1,0(t1)
	addiw t2,t1,5
.LendBlock_main:
	mv a0,t2
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
