package org.example;

import org.example.jdbc.RentalJdbcRepository;
import org.example.jdbc.UserJdbcRepository;
import org.example.jdbc.VehicleJdbcRepository;
import java.util.*;

public class Main{

    public static void main(String[] args){

        IVehicleRepository repozytorium;
        IUserRepository repozytoriumUserow;
        IRentalRepository repozytoriumWypozyczen;

        if(args.length > 0 && args[0].equalsIgnoreCase("jdbc")){
            System.out.println("-----====== Tryb JDBC ======-----");
            repozytorium = new VehicleJdbcRepository();
            repozytoriumUserow = new UserJdbcRepository();
            repozytoriumWypozyczen = new RentalJdbcRepository();
        }else{
            System.out.println("-----====== Tryb Hibernate ======-----");

            repozytorium = new HibernateVehicleRepository();
            repozytoriumUserow = new HibernateUserRepository();
            repozytoriumWypozyczen = new HibernateRentalRepository();
        }

        IVehicleCategoryConfigRepository configRepo = new VehicleCategoryConfigRepository();

        IAuthService auth = new AuthService(repozytoriumUserow);
        IRentalService rentalService = new RentalService(repozytoriumWypozyczen);

        VehicleCategoryConfigService configService = new VehicleCategoryConfigService(configRepo);
        VehicleValidator validator = new VehicleValidator(configService);
        IVehicleService vehicleService = new VehicleService(repozytorium, repozytoriumWypozyczen, validator);

        Scanner scanner = new Scanner(System.in);

        boolean systemDziala = true;

        while(systemDziala){
            System.out.println("\n-------== Menu ==-------");
            System.out.println("1. Zaloguj się do systemu");
            System.out.println("2. Zarejestruj się");
            System.out.println("0. Wyjdź z programu");
            System.out.print("Wybierz opcję: ");

            String opcjaStart = scanner.nextLine();

            if(opcjaStart.equals("0")){
                System.out.println("Koniec programu");
                systemDziala = false;
                break;     //////////////////////////////////////
            }else if(opcjaStart.equals("2")){
                System.out.println("\n-------== Rejestracja ==-------");
                System.out.print("Podaj nowy login: ");
                String nowyLogin = scanner.nextLine();

                System.out.print("Podaj hasło: ");
                String noweHaslo = scanner.nextLine();

                if(auth.register(nowyLogin, noweHaslo)){
                    System.out.println("Konto zostało pomyślnie utworzone");
                }else{
                    System.out.println("Błąd: Użytkownik o takim loginie już istnieje");
                }

                continue;

                /////////////////////////////////////////
            }else if(opcjaStart.equals("1") == false){
                System.out.println("Nieznana opcja, spróbuj ponownie");
                continue;
            }

            System.out.println("\n-------== Logowanie ==-------");

            System.out.print("Podaj login: ");
            String login = scanner.nextLine();

            System.out.print("Podaj hasło: ");
            String haslo = scanner.nextLine();

            User zalogowanyUser = auth.login(login, haslo);

            if(zalogowanyUser == null){
                System.out.println("Błędny login lub hasło\n");
                continue;
            }

            System.out.println("\nSukces: Zalogowano jako " + zalogowanyUser.getLogin() + " ( Rola: " + zalogowanyUser.getRole() + " )");

            boolean czy_petla = true;
            //////////////////////////////////////////////////////////////////////////////////////////////////////
            while(czy_petla){
                if(zalogowanyUser.getRole() == Role.ADMIN){
                    czy_petla = menuAdmina(scanner, repozytorium, repozytoriumUserow, repozytoriumWypozyczen, vehicleService, configService);
                }else{
                    czy_petla = menuUzytkownika(scanner, repozytorium, zalogowanyUser, vehicleService, rentalService, repozytoriumWypozyczen);
                }
            }
            //////////////////////////////////////////////////////////////////////////////////////////////////////
        }
        scanner.close();
    }

    private static boolean menuUzytkownika(Scanner scanner, IVehicleRepository repozytorium, User user, IVehicleService vehicleService, IRentalService rentalService, IRentalRepository repozytoriumWypozyczen){
        System.out.println("\n-------== wypożyczalnia samochodów ==-------");
        System.out.println("1. Wyświetl moje dane i wypożyczony pojazd");
        System.out.println("2. Wypożycz pojazd");
        System.out.println("3. Zwróć pojazd");
        System.out.println("0. Wyloguj się");
        System.out.print("Wybierz opcję: ");

        String numer = scanner.nextLine();

        Optional<Rental> userRental = Optional.empty();
        for (Rental x : repozytoriumWypozyczen.findAll()){
            if (x.getUser().getId().equals(user.getId()) && x.isActive()){
                userRental = Optional.of(x);
                break;
            }
        }

        switch(numer){
            case "1":
                System.out.println("\n---= Twoje dane =---");
                System.out.println("Login: " + user.getLogin() + " | Rola: " + user.getRole());

                if(userRental.isPresent()){
                    Optional<Vehicle> pojazd = repozytorium.findById(userRental.get().getVehicle().getId());
                    if(pojazd.isPresent()){
                        System.out.println("Wypożyczony pojazd: " + pojazd.get().toString());
                    }else{
                        System.out.println("Błąd: pojazd usunięty z bazy");
                    }
                }else{
                    System.out.println("Stan: Nie masz wypożyczonego pojazdu");
                }
                break;

            case "2":
                if (userRental.isPresent()){
                    System.out.println("Błąd: Masz już wypożyczony pojazd");
                    break;
                }
                System.out.println("\n---= Dostępne pojazdy =---");
                for(Vehicle x : vehicleService.getAvailableVehicles()){
                    System.out.println(x.toString());
                }

                System.out.print("\nPodaj ID pojazdu do wypożyczenia (pełny tekst UUID): ");
                String rentId = scanner.nextLine();

                if(repozytorium.findById(rentId).isEmpty()){
                    System.out.println("Błąd: Pojazd o podanym ID nie istnieje");
                }else{
                    if(rentalService.rentVehicle(user.getId(), rentId)){
                        System.out.println("Sukces: Wypożyczono pojazd o ID " + rentId);
                    }else{
                        System.out.println("Błąd: Ten pojazd jest już wypożyczony");
                    }
                }
                break;

            case "3":
                if(userRental.isEmpty()){
                    System.out.println("Błąd: Nie masz aktualnie wypożyczonego pojazdu");
                    break;
                }

                System.out.print("\nCzy potwierdzasz zwrot pojazdu o ID " + userRental.get().getVehicle().getId() + "? ( tak/nie ): ");
                String potwierdzenie = scanner.nextLine();

                if(potwierdzenie.equalsIgnoreCase("tak")){
                    if(rentalService.returnVehicle(user.getId())){
                        System.out.println("Sukces: Zwrócono pojazd");
                    }else{
                        System.out.println("Błąd: Wystąpił problem ze zwrotem pojazdu w bazie");
                    }
                }else{
                    System.out.println("Anulowano zwrot pojazdu");
                }
                break;

            case "0":
                System.out.println("Wylogowano pomyślnie");
                return false;

            default:
                System.out.println("Nieznana opcja, Spróbuj ponownie");
        }
        return true;
    }

    private static boolean menuAdmina(Scanner scanner, IVehicleRepository repozytorium, IUserRepository repozytoriumUserow, IRentalRepository repozytoriumWypozyczen, IVehicleService vehicleService, VehicleCategoryConfigService configService){
        System.out.println("\n-------== Menu admina ==-------");
        System.out.println("1. Wyświetl listę wszystkich samochodów");
        System.out.println("2. Dodaj nowy pojazd");
        System.out.println("3. Usuń pojazd");
        System.out.println("4. Wyświetl listę użytkowników i ich pojazdy");
        System.out.println("5. Usuń użytkownika");
        System.out.println("0. Wyloguj się");
        System.out.print("Wybierz opcję: ");

        String numer = scanner.nextLine();

        switch (numer){
            case "1":
                System.out.println("\n---= Lista pojazdów =---");
                List<Vehicle> listaPoj = vehicleService.getAllVehicles();

                if(listaPoj.isEmpty()){
                    System.out.println("Brak pojazdów w systemie");
                }else{
                    for(Vehicle x : listaPoj){
                        System.out.println(x.toString());
                    }
                }
                break;

            case "2":
                System.out.println("\n---= Dodawanie pojazdu =---");
                System.out.println("Dostępne kategorie:");
                for(VehicleCategoryConfig c : configService.getAllCategories()){
                    System.out.println("- " + c.getCategory());
                }
                System.out.print("Podaj kategorię pojazdu: ");
                String category = scanner.nextLine();

                Optional<VehicleCategoryConfig> regulyOpcja = configService.getByCategory(category);
                if(regulyOpcja.isEmpty()){
                    System.out.println("Błąd: Nie ma takiej kategorii w pliku JSON");
                    break;
                }

                try {
                    System.out.print("Podaj markę: ");
                    String brand = scanner.nextLine();

                    System.out.print("Podaj model: ");
                    String model = scanner.nextLine();

                    System.out.print("Podaj rok: ");
                    int year = Integer.parseInt(scanner.nextLine());

                    System.out.print("Podaj cenę: ");
                    double price = Double.parseDouble(scanner.nextLine());

                    System.out.print("Podaj rejestrację: ");
                    String plate = scanner.nextLine();

                    Map<String, Object> attributes = new HashMap<>();
                    VehicleCategoryConfig reguly = regulyOpcja.get();

                    if(reguly.getAttributes() != null){
                        for(Map.Entry<String, String> reg : reguly.getAttributes().entrySet()){
                            System.out.print("Podaj atrybut specyficzny " + reg.getKey() + " (typ " + reg.getValue() + "): ");
                            String wartosc = scanner.nextLine();

                            if(reg.getValue().equalsIgnoreCase("number")){
                                attributes.put(reg.getKey(), Double.parseDouble(wartosc));
                            }else if(reg.getValue().equalsIgnoreCase("boolean")){
                                attributes.put(reg.getKey(), Boolean.parseBoolean(wartosc));
                            }else{
                                attributes.put(reg.getKey(), wartosc);
                            }
                        }
                    }

                    Vehicle v = Vehicle.builder()
                            .id(null)
                            .brand(brand)
                            .model(model)
                            .year(year)
                            .price(price)
                            .plate(plate)
                            .category(category)
                            .attributes(attributes)
                            .build();

                    vehicleService.addVehicle(v);
                    System.out.println("Sukces: Pojazd (" + category + ") dodany");

                }catch(NumberFormatException e){
                    System.out.println("Błąd: Oczekiwano liczby");
                }catch(IllegalArgumentException e){
                    System.out.println("Błąd walidacji: " + e.getMessage());
                }
                break;

            case "3":
                System.out.print("\nPodaj ID pojazdu do usunięcia (pełny tekst UUID): ");
                String usuwaneId = scanner.nextLine();

                Optional<Vehicle> vec = repozytorium.findById(usuwaneId);
                if(vec.isPresent()){
                    try{
                        vehicleService.removeVehicle(usuwaneId);
                        System.out.println("Sukces: Usunięto pojazd o ID " + usuwaneId);
                    }catch(Exception e){
                        System.out.println("Błąd: " + e.getMessage());
                    }
                }else{
                    System.out.println("Błąd: Pojazd o takim ID nie istnieje");
                }
                break;

            case "4":
                System.out.println("\n---= Lista użytkowników =---");
                List<User> ListaUserow = repozytoriumUserow.findAll();

                if(ListaUserow.isEmpty()){
                    System.out.println("Brak użytkowników w systemie");
                }else{
                    for(User x : ListaUserow){
                        System.out.print("Login: " + x.getLogin() + " | Rola: " + x.getRole() + " | Wypożyczone: ");

                        Optional<Rental> activeRental = Optional.empty();
                        for (Rental xx : repozytoriumWypozyczen.findAll()){
                            if (xx.getUser().getId().equals(x.getId()) && xx.isActive()){
                                activeRental = Optional.of(xx);
                                break;
                            }
                        }

                        if(activeRental.isPresent()){
                            Optional<Vehicle> pojazd = repozytorium.findById(activeRental.get().getVehicle().getId());
                            if(pojazd.isPresent()){
                                System.out.println(pojazd.get().getBrand() + " " + pojazd.get().getModel() + " (ID: " + pojazd.get().getId() + ")");
                            }else{
                                System.out.println("Nieznany pojazd (ID: " + activeRental.get().getVehicle().getId() + ")");
                            }
                        }else{
                            System.out.println("Brak");
                        }
                    }
                }
                break;
            case "5":

                System.out.print("\nPodaj login użytkownika do usunięcia: ");
                String loginDoUsuniecia = scanner.nextLine();

                Optional<User> sprawdzanyUserOpt = repozytoriumUserow.findByLogin(loginDoUsuniecia);

                if(sprawdzanyUserOpt.isEmpty()){
                    System.out.println("Błąd: Taki użytkownik nie istnieje");
                }else {
                    User sprawdzanyUser = sprawdzanyUserOpt.get();

                    if(sprawdzanyUser.getRole() == Role.ADMIN){
                        System.out.println("Błąd: Nie można usunąć konta administratora");
                    }else{
                        repozytoriumUserow.deleteById(sprawdzanyUser.getId());
                        System.out.println("Sukces: Usunięto użytkownika " + loginDoUsuniecia);
                    }
                }
                break;

            case "0":
                System.out.println("Pomyslnie wylogowano");
                return false;

            default:
                System.out.println("Nieznana opcja, Spróbuj ponownie");
        }
        return true;
    }
}