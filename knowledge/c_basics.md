# C Basics: Variables and Data Types

## Introduction
In C programming, variables are containers for storing data values. Each variable has a specific data type that determines what kind of data it can hold and how much memory it occupies.

## Basic Data Types

### 1. Integer Types
- `int` - Stores whole numbers (4 bytes typically)
- `short` - Short integer (2 bytes)
- `long` - Long integer (4 or 8 bytes)
- `long long` - Very long integer (8 bytes)

### 2. Floating Point Types
- `float` - Single precision floating point (4 bytes)
- `double` - Double precision floating point (8 bytes)
- `long double` - Extended precision (8-16 bytes)

### 3. Character Type
- `char` - Single character (1 byte)
- Can store ASCII characters or small integers

### 4. Void Type
- `void` - Represents absence of type

## Variable Declaration
```c
// Syntax: type variable_name;
int age;
float height;
char grade;

// Multiple declaration
int x, y, z;
```

## Variable Initialization
```c
// Declaration + initialization
int age = 25;
float height = 1.75;
char grade = 'A';

// Assign after declaration
int score;
score = 95;
```

## Type Qualifiers
- `const` - Value cannot be changed after initialization
- `unsigned` - Only non-negative values (extends positive range)
- `signed` - Can be positive or negative (default)

## Constants
```c
const int MAX_SCORE = 100;
#define PI 3.14159
```

## Common Mistakes
1. Using wrong data type for the value range
2. Forgetting that integer division truncates decimals
3. Using `=` instead of `==` for comparison
4. Not initializing variables before use
5. Overflow: values exceeding the type's range

## Best Practices
1. Use meaningful variable names
2. Initialize variables at declaration when possible
3. Use `const` for values that shouldn't change
4. Choose the smallest type that fits your needs
5. Follow naming conventions (camelCase or snake_case)
