# Pointers

## Introduction
Pointers are variables that store memory addresses. They are one of C's most powerful features, enabling direct memory manipulation, dynamic memory allocation, and efficient data handling.

## What is a Pointer?
A pointer holds the address of another variable in memory.

```c
int x = 42;
int *p = &x;  // p is a pointer to x, &x is the address of x

// x is an int with value 42
// p is a pointer that stores the memory address of x
```

## Pointer Operators

### Address-of operator: &
Gets the memory address of a variable.

```c
int num = 100;
printf("%p", &num);  // Prints memory address of num
```

### Dereference operator: *
Accesses the value at the address a pointer points to.

```c
int x = 42;
int *p = &x;

printf("%d", *p);  // 42 (value at address p)
*p = 99;           // Change x through pointer
printf("%d", x);   // 99
```

## Pointer Declaration
```c
int *intPtr;     // Pointer to int
float *floatPtr; // Pointer to float
char *charPtr;   // Pointer to char

// Multiple pointers - each needs its own *
int *a, *b;  // Both are pointers
int *c, d;   // c is pointer, d is regular int
```

## Null Pointers
A pointer pointing to nothing (address 0).

```c
int *p = NULL;  // Null pointer
// Always check if pointer is null before using!
if (p != NULL) {
    *p = 42;  // Safe
}
```

## Pointers and Arrays
Arrays and pointers are closely related in C.

```c
int arr[5] = {10, 20, 30, 40, 50};
int *p = arr;  // Array name is address of first element

printf("%d", *p);      // 10 (arr[0])
printf("%d", *(p+1));  // 20 (arr[1])
printf("%d", p[2]);    // 30 (arr[2]) - array syntax works with pointers too!
```

Pointer arithmetic:
- `p + 1` points to next element (not next byte!)
- `++p` moves pointer forward one element
- `p - arr` gives index

## Pass-by-Reference with Pointers
Pointers let functions modify original variables.

```c
void swap(int *a, int *b) {
    int temp = *a;
    *a = *b;
    *b = temp;
}

int main() {
    int x = 5, y = 10;
    swap(&x, &y);  // Pass addresses
    printf("%d %d", x, y);  // 10 5
    return 0;
}
```

## Pointers and Functions
Pointers let functions return multiple values or modify large data efficiently.

```c
// Return multiple values via pointers
void calculate(int a, int b, int *sum, int *product) {
    *sum = a + b;
    *product = a * b;
}

int main() {
    int s, p;
    calculate(3, 4, &s, &p);
    printf("Sum: %d, Product: %d\n", s, p);
    return 0;
}
```

## Dynamic Memory Allocation
Pointers enable manual memory management.

```c
#include <stdlib.h>

int main() {
    // Allocate memory
    int *ptr = (int*)malloc(sizeof(int));
    if (ptr == NULL) {
        // Handle allocation failure
        return 1;
    }
    
    *ptr = 42;  // Use the memory
    
    free(ptr);  // Free the memory when done
    ptr = NULL; // Good practice
    
    return 0;
}
```

Common functions:
- `malloc(size)` - Allocate uninitialized memory
- `calloc(count, size)` - Allocate zero-initialized memory
- `realloc(ptr, size)` - Resize allocated memory
- `free(ptr)` - Release allocated memory

## Common Mistakes
1. Dereferencing null or uninitialized pointers
2. Memory leaks (forgetting to `free` allocated memory)
3. Use-after-free (accessing memory after freeing it)
4. Double-free (freeing the same memory twice)
5. Confusing pointer value vs. pointed-to value
6. Off-by-one errors in pointer arithmetic

## Best Practices
1. Always initialize pointers (NULL if nothing else)
2. Check for NULL before dereferencing
3. Always free allocated memory
4. Set pointers to NULL after freeing
5. Use `const` with pointers when the data shouldn't change
6. Be careful with pointer arithmetic - know your types
7. Document who owns memory and who should free it
