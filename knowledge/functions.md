# Functions

## Introduction
Functions are reusable blocks of code that perform specific tasks. They help organize code, reduce repetition, and make programs more maintainable.

## Function Structure
```c
return_type function_name(parameters) {
    // function body
    return value;
}
```

## Example Function
```c
int add(int a, int b) {
    return a + b;
}
```

## Function Declaration (Prototype)
Before using a function, the compiler needs to know about it.

```c
// Declaration (prototype)
int add(int a, int b);

int main() {
    int result = add(3, 5);  // Usage
    return 0;
}

// Definition
int add(int a, int b) {
    return a + b;
}
```

## Function Parameters
Parameters are inputs to functions.

```c
// No parameters
void printHello() {
    printf("Hello!\n");
}

// Multiple parameters
int multiply(int x, int y) {
    return x * y;
}
```

## Return Types
```c
// Returns nothing (void)
void printMessage() {
    printf("Hello\n");
}

// Returns integer
int square(int n) {
    return n * n;
}

// Returns floating point
float average(float a, float b) {
    return (a + b) / 2;
}
```

## Pass by Value
In C, arguments are passed by value - functions get copies.

```c
void increment(int x) {
    x = x + 1;  // Only modifies the copy
}

int main() {
    int num = 5;
    increment(num);
    printf("%d", num);  // Still 5!
    return 0;
}
```

To modify original variables, you need pointers (covered later).

## Recursion
A function calling itself.

```c
int factorial(int n) {
    if (n <= 1) {
        return 1;  // Base case
    }
    return n * factorial(n - 1);  // Recursive call
}
```

## Common Mistakes
1. Forgetting the return statement in non-void functions
2. Mismatched return type
3. Calling a function before its declaration
4. Infinite recursion (missing base case)
5. Too many parameters (hard to read and use)

## Best Practices
1. Keep functions short and focused (single responsibility)
2. Use descriptive function names
3. Always declare function prototypes
4. Document what functions do, parameters, and return values
5. Keep parameter count low (ideally 0-3)
6. Use meaningful parameter names
