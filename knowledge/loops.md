# Loops: For, While, Do-While

## Introduction
Loops allow you to repeatedly execute a block of code. They are essential for tasks that need to run multiple times.

## While Loop
Repeats while a condition is true. Check happens BEFORE each iteration.

```c
int i = 0;
while (i < 5) {
    printf("%d\n", i);
    i++;
}
// Output: 0 1 2 3 4
```

## Do-While Loop
Repeats while a condition is true. Check happens AFTER each iteration.
Guarantees at least one execution.

```c
int i = 0;
do {
    printf("%d\n", i);
    i++;
} while (i < 5);
```

## For Loop
Most common loop. Has initialization, condition, and increment in one line.

```c
for (int i = 0; i < 5; i++) {
    printf("%d\n", i);
}
```

Parts of a for loop:
- Initialization: runs once before loop starts (`int i = 0`)
- Condition: checked before each iteration (`i < 5`)
- Increment: runs after each iteration (`i++`)

## Break and Continue

### Break
Exit the loop immediately.

```c
for (int i = 0; i < 10; i++) {
    if (i == 5) {
        break; // Exit loop when i is 5
    }
    printf("%d ", i);
}
// Output: 0 1 2 3 4
```

### Continue
Skip the rest of the current iteration.

```c
for (int i = 0; i < 5; i++) {
    if (i == 2) {
        continue; // Skip when i is 2
    }
    printf("%d ", i);
}
// Output: 0 1 3 4
```

## Nested Loops
Loops inside loops.

```c
// Print a 3x3 grid
for (int i = 0; i < 3; i++) {
    for (int j = 0; j < 3; j++) {
        printf("(%d,%d) ", i, j);
    }
    printf("\n");
}
```

## Common Mistakes
1. Infinite loops - forgetting to increment the counter
2. Off-by-one errors (using `<=` instead of `<`)
3. Using wrong variable in loop condition
4. Modifying the loop counter inside the loop body unexpectedly
5. Semicolon after loop condition: `while (x); { ... }`

## Best Practices
1. Use `for` loops when you know the number of iterations
2. Use `while` loops when you don't know how many iterations
3. Use meaningful variable names (not just `i`, `j`, `k`)
4. Keep loop bodies short and focused
5. Avoid `goto` statements - use structured control flow
6. Prefer `for` over `while` when there's a clear counter
