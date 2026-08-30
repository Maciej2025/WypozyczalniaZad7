package org.example;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class HibernateRentalRepository implements IRentalRepository{

    @Override
    public List<Rental> findAll(){
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            return session.createQuery("FROM Rental", Rental.class).list();
        }catch(Exception e){
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    @Override
    public Optional<Rental> findById(String id){
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            Rental rental = session.get(Rental.class, id);
            return Optional.ofNullable(rental);
        }catch(Exception e){
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public Rental save(Rental rental){
        Transaction transaction = null;
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            transaction = session.beginTransaction();

            if(rental.getId() == null || rental.getId().isBlank()){
                rental.setId(UUID.randomUUID().toString());
            }

            Rental savedRental = session.merge(rental);
            transaction.commit();

            return savedRental;
        }catch(Exception e){
            if(transaction != null){
                transaction.rollback();
            }
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public void deleteById(String id){
        Transaction transaction = null;
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            transaction = session.beginTransaction();

            Rental rental = session.get(Rental.class, id);
            if(rental != null){
                session.remove(rental);
            }

            transaction.commit();
        }catch(Exception e){
            if(transaction != null){
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }

    @Override
    public Optional<Rental> findByVehicleIdAndReturnDateIsNull(String vehicleId) {
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            Rental rental = session.createQuery(
                            "FROM Rental r WHERE r.vehicle.id = :vId AND (r.returnDateTime IS NULL OR r.returnDateTime = '')", Rental.class)
                    .setParameter("vId", vehicleId)
                    .uniqueResult();

            return Optional.ofNullable(rental);
        }catch(Exception e){
            e.printStackTrace();
            return Optional.empty();
        }
    }
}