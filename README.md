# C Language AI Tutor (Java Edition)

A multi-agent C programming learning assistant built with Java, Spring Boot, and LangChain4j. This project demonstrates modern AI engineering patterns including multi-agent collaboration, MCP-style tools, and 3-layer quality assurance.

## Architecture Overview

```
┌─────────────────────────────────────────────────────┐
│              Orchestrator (Pipeline)                │
└─────────────────────────────────────────────────────┘
         │              │              │
         ▼              ▼              ▼
   ┌──────────┐   ┌──────────┐   ┌──────────┐
   │ Lecturer │   │ Examiner │   │ Reviewer │
   │  Agent   │   │  Agent   │   │  Agent   │
   └──────────┘   └──────────┘   └──────────┘
         │              │              │
         └──────────────┼──────────────┘
                        ▼
              ┌─────────────────┐
              │  Quality Judge  │
              │  3-Layer Check  │
              └─────────────────┘
                        │
         ┌──────────────┴──────────────┐
         ▼              ▼              ▼
   ┌──────────┐   ┌──────────┐   ┌──────────┐
   │Structural│   │ Objective│   │ LLM Review│
   │Validation│   │(Compile/Run│  │  Quality │
   └──────────┘   └──────────┘   └──────────┘
                        │
                        ▼
              ┌─────────────────┐
              │  Learning Memory│
              │  (File-based)   │
              └─────────────────┘
                        │
         ┌──────────────┴──────────────┐
         ▼                             ▼
   ┌──────────┐                 ┌──────────┐
   │ MCP Tools│                 │Knowledge│
   │ Registry │                 │  Base   │
   └──────────┘                 └──────────┘
         │
   ┌─────┴──────┐
   ▼            ▼
Code Exec   Doc Search
```

## Key Features

### Multi-Agent System
- **Lecturer Agent**: Teaches concepts with clear explanations and code examples
- **Examiner Agent**: Creates exercises with test cases tailored to difficulty
- **Reviewer Agent**: Reviews student code with detailed feedback and scoring
- **Orchestrator**: Manages agent pipeline, quality gates, and flow control

### MCP-Style Tool System
- **Code Executor**: Compiles and runs C code for objective validation
- **Doc Search**: Searches knowledge base for reference material
- Tool definitions with name, description, input schema, and handler
- Extensible registry pattern for adding new tools

### 3-Layer Quality Assurance
1. **Structural Validation**: Jakarta Validation annotations ensure data integrity
2. **Objective Validation**: Code compilation and test case execution verify correctness
3. **LLM Review**: Second LLM evaluates output quality and educational value

### Learning Memory System
- Topic mastery tracking with moving average algorithm
- Error log for review and spaced repetition
- Session history and progress statistics
- File-based persistence (no database needed)

## Tech Stack

- **Java 17+** - Core language
- **Spring Boot 3.x** - Application framework
- **LangChain4j** - LLM integration and AI patterns
- **Jackson** - JSON processing
- **Jakarta Validation** - Structured output validation
- **Lombok** - Boilerplate reduction
- **GCC** - C code compilation (external dependency)

## Getting Started

### Prerequisites
- Java 17 or higher
- Maven
- GCC compiler (for code execution feature)
- OpenAI API key (or compatible API endpoint)

### Installation

1. Clone the repository:
```bash
git clone <repository-url>
cd c-lang-tutor-java
```

2. Configure your API key:
```bash
export OPENAI_API_KEY=your-api-key
```

3. Build the project:
```bash
mvn clean package
```

4. Run the application:
```bash
java -jar target/c-lang-tutor-1.0.0.jar
```

### Configuration

Create `application.properties` in the resources directory:

```properties
# LLM Configuration
llm.provider=openai
llm.api-key=${OPENAI_API_KEY:}
llm.base-url=https://api.openai.com/v1
llm.model=gpt-4o-mini
llm.temperature=0.7

# Application Settings
app.data-path=./data
app.knowledge-path=./knowledge
app.max-retry-attempts=2
```

## Usage

### Interactive CLI
Run the application and use these commands:

```
learn [topic]   Start a learning session
topics          List available topics
stats           Show learning statistics
tools           Show available MCP tools
help            Show help message
exit            Exit the program
```

### Example Session
```
> learn variables

Starting lesson on 'variables'...

============================================================
  LESSON: Variables and Data Types
============================================================

📚 Concept:
In C programming, variables are containers for storing data values...

🔑 Key Points:
  1. Every variable has a type that determines its size and behavior
  2. Variables must be declared before use
  3. Common types: int, float, char, double

💻 Code Example:
```c
#include <stdio.h>

int main() {
    int age = 25;
    float height = 1.75;
    char grade = 'A';
    
    printf("Age: %d\n", age);
    printf("Height: %.2f\n", height);
    printf("Grade: %c\n", grade);
    
    return 0;
}
```

...

🎯 EXERCISE
...

Enter your code (type 'done' on a new line when finished):
```

### Programmatic Usage

```java
@Autowired
private Orchestrator orchestrator;

// Start a learning session
SessionResult session = orchestrator.runLearningSession("loops", "easy");
LectureContent lecture = session.getLecture();
Exercise exercise = session.getExercise();

// Review student submission
CodeReview review = orchestrator.reviewSubmission(
    userCode,
    "loops",
    exercise
);

System.out.println("Score: " + review.getScore());
System.out.println("Feedback: " + review.getOverallFeedback());
```

## Project Structure

```
src/main/java/com/clangtutor/
├── CLangTutorApplication.java    # Main application entry
├── CliRunner.java                # CLI interface
├── agents/                       # AI agents
│   ├── LecturerAgent.java        # Teaches concepts
│   ├── ExaminerAgent.java        # Creates exercises
│   └── ReviewerAgent.java        # Reviews code
├── orchestrator/                 # Multi-agent coordination
│   └── Orchestrator.java         # Pipeline coordinator
├── tools/                        # MCP tool system
│   ├── ToolDefinition.java       # Tool definition model
│   ├── ToolRegistry.java         # Tool registration & execution
│   ├── CodeExecutor.java         # C code execution tool
│   └── DocSearch.java            # Knowledge base search tool
├── quality/                      # Quality assurance
│   └── QualityJudger.java        # 3-layer quality checker
├── memory/                       # Learning memory system
│   └── LearningMemory.java       # Memory persistence & analytics
├── config/                       # Configuration
│   ├── AppProperties.java        # App settings
│   └── LlmConfig.java            # LLM configuration
└── utils/                        # Utilities
    └── Schema.java               # Data schema definitions

knowledge/                        # Knowledge base
├── c_basics.md
├── control_flow.md
├── loops.md
├── functions.md
├── arrays.md
└── pointers.md
```

## Design Patterns

### 1. Orchestrator Pattern
Central coordinator manages the flow between specialized agents, ensuring quality gates are passed before proceeding.

### 2. Tool Registry Pattern
Tools are registered declaratively with schemas, enabling LLM discovery and use. Implements MCP concepts.

### 3. Layered Quality Assurance
Three independent validation layers catch different types of errors, from structural to subjective.

### 4. Memory Persistence Pattern
File-based storage enables learning tracking without database complexity, easily upgradeable.

## Extending the System

### Adding a New Agent
1. Create a new agent class in `agents/` package
2. Inject required dependencies (ChatLanguageModel, tools)
3. Define the agent's system prompt and output schema
4. Add the agent to the Orchestrator pipeline

### Adding a New Tool
1. Create a tool component with the business logic
2. Register it in `ToolRegistry.init()` with name, description, and schema
3. Agents can now discover and use the tool

### Adding Knowledge Base Topics
1. Create a new `.md` file in the `knowledge/` directory
2. Use clear headings and code examples
3. The DocSearch tool automatically picks it up on startup

## Comparison with JavaScript Version

This Java/Spring Boot version of C-Lang-Tutor mirrors the JavaScript/Node.js version in functionality but uses Java ecosystem tools:

| Feature | JavaScript Version | Java Version |
|---------|-------------------|--------------|
| Framework | Node.js + LangChain.js | Spring Boot + LangChain4j |
| Validation | Zod | Jakarta Validation |
| JSON | Native JSON | Jackson |
| Build Tool | npm/package.json | Maven/pom.xml |
| Dependency Injection | ES modules | Spring DI |
| CLI | Readline | Scanner + CommandLineRunner |

## Contributing

This project is designed as a learning tool for both C programming students and AI engineers. Contributions welcome:

1. Add more knowledge base topics
2. Add new agents or tools
3. Improve quality checks
4. Add tests
5. Fix bugs or improve documentation

## License

This project is for educational purposes.

## Acknowledgments

- Inspired by real-world AI tutoring systems
- Built with LangChain4j for Java AI integration
- Demonstrates production-ready multi-agent architecture patterns
