#include <stdio.h>

//This code is not right it does stack dumping

void main(){
    int a[] = {1,2,3};
    int *p = a;
    *(p+3) = 10;
    printf("%d\n",*(p+3));
}