package studentcardservice.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import studentcardservice.entity.Card;
import studentcardservice.entity.CardProgram;
import studentcardservice.entity.ProgramType;
import studentcardservice.repository.CardProgramRepository;
import studentcardservice.repository.CardRepository;

// Inserts demo data at startup, only when the database has no program yet
@Configuration
public class DataInitializer {

    @Bean
    ApplicationRunner initCards(CardProgramRepository programs, CardRepository cards) {
        return args -> {
            if (programs.count() > 0) {
                return;
            }

            CardProgram students = programs.save(program("Web Architecture", ProgramType.STUDENT, "4DAS10", "#B00020"));
            CardProgram teachers = programs.save(program("Teaching Staff", ProgramType.TEACHER, null, "#1F2937"));

            cards.save(card("demo-student-1", "STU-0001", "Demo Student One", students));
            cards.save(card("demo-student-2", "STU-0002", "Demo Student Two", students));
            cards.save(card("demo-teacher-1", "TEA-0001", "Demo Teacher", teachers));
        };
    }

    private static CardProgram program(String name, ProgramType type, String className, String color) {
        CardProgram program = new CardProgram();
        program.setName(name);
        program.setType(type);
        program.setClassName(className);
        program.setBackgroundColor(color);
        program.setForegroundColor("#FFFFFF");
        return program;
    }

    private static Card card(String userId, String cardNumber, String fullName, CardProgram program) {
        Card card = new Card();
        card.setUserId(userId);
        card.setCardNumber(cardNumber);
        card.setFullName(fullName);
        card.setProgram(program);
        return card;
    }
}
