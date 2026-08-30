package org.example;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class HibernateVehicleRepository implements IVehicleRepository{

    @Override
    public List<Vehicle> findAll(){
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            return session.createQuery("FROM Vehicle", Vehicle.class).list();
        }catch(Exception e){
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    @Override
    public Optional<Vehicle> findById(String id){
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            Vehicle vehicle = session.get(Vehicle.class, id);
            return Optional.ofNullable(vehicle);
        }catch(Exception e){
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public Vehicle save(Vehicle vehicle){
        Transaction transaction = null;
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            transaction = session.beginTransaction();

            if(vehicle.getId() == null || vehicle.getId().isBlank()){
                vehicle.setId(UUID.randomUUID().toString());
            }

            Vehicle savedVehicle = session.merge(vehicle);
            transaction.commit();

            return savedVehicle;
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

            Vehicle vehicle = session.get(Vehicle.class, id);
            if(vehicle != null){
                session.remove(vehicle);
            }

            transaction.commit();
        }catch(Exception e){
            if(transaction != null){
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }
}