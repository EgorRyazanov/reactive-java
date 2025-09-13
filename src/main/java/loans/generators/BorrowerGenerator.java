package loans.generators;

import loans.models.Borrower;
import loans.utils.Constants;
import java.time.LocalDate;
import java.util.Random;

public class BorrowerGenerator {
    private static final Random random = new Random();

    public static Borrower generateBorrower() {
        String firstName = Constants.RUSSIAN_FIRST_NAMES[random.nextInt(Constants.RUSSIAN_FIRST_NAMES.length)];
        String lastName = Constants.RUSSIAN_LAST_NAMES[random.nextInt(Constants.RUSSIAN_LAST_NAMES.length)];
        String middleName = Constants.RUSSIAN_MIDDLE_NAMES[random.nextInt(Constants.RUSSIAN_MIDDLE_NAMES.length)];
        String fullName = String.format("%s %s %s", lastName, firstName, middleName) ;

        String passportNumber = generatePassportNumber();
        LocalDate birthDate = generateBirthDate();
        double monthlyIncome = Constants.MIN_MONTHLY_INCOME + random.nextDouble() * Constants.MONTHLY_INCOME_GAP;
        int creditScore = Constants.MIN_CREDIT_SCORE + random.nextInt(Constants.MAX_CREDIT_SCORE);

        return new Borrower(fullName, passportNumber, birthDate, monthlyIncome, creditScore);
    }

    private static String generatePassportNumber() {
        return String.format("%04d", random.nextInt(10000)) + " " +
                String.format("%06d", random.nextInt(1000000));
    }

    private static LocalDate generateBirthDate() {
        int currentYear = LocalDate.now().getYear();
        int year = currentYear - Constants.MIN_AGE - random.nextInt(Constants.MAX_AGE - Constants.MIN_AGE + 1);
        int month = 1 + random.nextInt(12);
        int maxDay = java.time.YearMonth.of(year, month).lengthOfMonth();
        int day = 1 + random.nextInt(maxDay);
        return LocalDate.of(year, month, day);
    }
}