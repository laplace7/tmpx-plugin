set8    .macro
        lda #\2
        sta \1
        .endm

set16   .macro
        lda #<\2
        sta \1
        lda #>\2
        sta \1+1
        .endm

setxy   .macro
        ldx #<\1
        ldy #>\1
        .endm
