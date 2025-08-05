.section .text
.global ifElseIf
ifElseIf:
	addi sp,sp,-16
	sd ra,8(sp)
	sd s0,0(sp)
	addi s0,sp,16
	li a0,-5
	ld s0,0(sp)
	ld ra,8(sp)
	addi sp,sp,16
	ret
.global main
main:
.Lentry_main:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	call ifElseIf
	mv t0,a0
	mv a0,t0
	sw t0,-32(s0)
	call putint
	lw t0,-32(s0)
.LendBlock_main:
	li a0,0
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
