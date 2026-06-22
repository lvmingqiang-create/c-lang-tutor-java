# Arrays

## Introduction
Arrays are collections of elements of the same type, stored in contiguous memory locations. They allow you to store multiple values in a single variable.

## Array Declaration
```c
// type array_name[size];
int numbers[5];  // Array of 5 integers
float prices[10];  // Array of 10 floats
char name[20];  // Array of 20 characters (string)
```

## Array Initialization
```c
// Initialize at declaration
int numbers[5] = {10, 20, 30, 40, 50};

// Partial initialization (rest are zero)
int scores[5] = {95, 87};  // {95, 87, 0, 0, 0}

// Let compiler count size
int values[] = {1, 2, 3, 4, 5};  // Size 5
```

## Accessing Array Elements
Arrays are zero-indexed - first element is index 0.

```c
int numbers[5] = {10, 20, 30, 40, 50};

printf("%d", numbers[0]);  // 10
printf("%d", numbers[2]);  // 30

numbers[1] = 25;  // Assign new value
```

## Array Bounds
C does NOT check array bounds! Accessing out of bounds causes undefined behavior.

```c
int arr[5];
arr[10] = 42;  // BAD! No error, but can crash or corrupt data
```

## Iterating Through Arrays
```c
int scores[5] = {85, 90, 78, 92, 88};

for (int i = 0; i < 5; i++) {
    printf("Score %d: %d\n", i, scores[i]);
}
```

## Multi-dimensional Arrays
```c
// 2D array (matrix)
int matrix[3][3] = {
    {1, 2, 3},
    {4, 5, 6},
    {7, 8, 9}
};

// Access element at row 1, column 2
printf("%d", matrix[1][2]);  // 6

// Iterate through 2D array
for (int i = 0; i < 3; i++) {
    for (int j = 0; j < 3; j++) {
        printf("%d ", matrix[i][j]);
    }
    printf("\n");
}
```

## Strings as Character Arrays
In C, strings are arrays of chars ending with '\0' (null terminator).

```c
char name[] = "Hello";  // {'H', 'e', 'l', 'l', 'o', '\0'}
// Size is 6 (5 characters + null terminator)

// String input
char str[100];
scanf("%s", str);  // Note: no & for arrays

// String functions (from <string.h>)
#include <string.h>

strlen(str);        // Length
strcpy(dest, src);  // Copy
strcat(dest, src);  // Concatenate
strcmp(a, b);       // Compare
```

## Common Mistakes
1. Off-by-one errors (index from 1 instead of 0)
2. Array out of bounds access
3. Forgetting null terminator in strings
4. Trying to assign arrays with `=` (can't do that!)
5. Confusing array size with index range

## Best Practices
1. Use `sizeof(array) / sizeof(array[0])` to get array size
2. Always validate array indices
3. Use meaningful array names
4. Use constants for array sizes
5. Initialize arrays properly
6. Be careful with string buffer sizes to avoid overflow
