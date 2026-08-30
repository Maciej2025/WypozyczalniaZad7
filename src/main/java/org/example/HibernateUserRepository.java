package org.example;

import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class HibernateUserRepository implements IUserRepository{

    @Override
    public Optional<User> findByLogin(String login){
        try (Session session = HibernateConfig.getSessionFactory().openSession()){
            User user = session.createQuery("FROM User WHERE login = :login", User.class)
                    .setParameter("login", login)
                    .uniqueResult();

            return Optional.ofNullable(user);
        } catch(Exception e){
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public Optional<User> findById(String id){
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            User user = session.get(User.class, id);
            return Optional.ofNullable(user);
        }catch(Exception e){
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public List<User> findAll(){
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            return session.createQuery("FROM User", User.class).list();
        }catch(Exception e){
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    @Override
    public User save(User user){
        Transaction transaction = null;
        try(Session session = HibernateConfig.getSessionFactory().openSession()){
            transaction = session.beginTransaction();

            if(user.getId() == null || user.getId().isBlank()){
                user.setId(UUID.randomUUID().toString());
            }

            User savedUser = session.merge(user);
            transaction.commit();

            return savedUser;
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

            User user = session.get(User.class, id);
            if(user != null){
                session.remove(user);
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