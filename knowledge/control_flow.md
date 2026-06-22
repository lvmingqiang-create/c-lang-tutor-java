# Control Flow: If, Else, Switch

## Introduction
Control flow statements allow you to make decisions in your program. They let you execute different code blocks based on conditions.

## If Statement
The `if` statement executes a block of code if a condition is true.

```c
if (condition) {
    // code to run if condition is true
}
```

## If-Else Statement
Adds an alternative block when the condition is false.

```c
if (score >= 60) {
    printf("You passed!\n");
} else {
    printf("You failed.\n");
}
```

## Else If Chain
Multiple conditions in sequence.

```c
if (score >= 90) {
    printf("Grade: A\n");
} else if (score >= 80) {
    printf("Grade: B\n");
} else if (score >= 70) {
    printf("Grade: C\n");
} else if (score >= 60) {
    printf("Grade: D\n");
} else {
    printf("Grade: F\n");
}
```

## Relational Operators
- `>`  Greater than
- `<`  Less than
- `>=` Greater than or equal
- `<=` Less than or equal
- `==` Equal to
- `!=` Not equal to

## Logical Operators
- `&&` AND (both conditions true)
- `||` OR (either condition true)
- `!`  NOT (invert condition)

## Switch Statement
Used for multiple possible values of a single expression.

```c
switch (day) {
    case 1:
        printf("Monday\n");
        break;
    case 2:
        printf("Tuesday\n");
        break;
    case 3:
        printf("Wednesday\n");
        break;
    default:
        printf("Other day\n");
}
```

## Ternary Operator
Shorthand for simple if-else.

```c
// Syntax: condition ? value_if_true : value_if_false
int max = (a > b) ? a : b;
```

## Common Mistakes
1. Using `=` instead of `==` (assignment vs comparison)
2. Forgetting `break` in switch statements (fall-through)
3. Dangling else - else matches nearest if, not indentation
4. Overcomplicating conditions with too many nested ifs

## Best Practices
1. Use braces `{}` even for single-line blocks
2. Keep conditions simple and readable
3. Use switch for multiple discrete values
4. Always have a default case in switch
5. Avoid deep nesting - refactor if more than 3 levels
