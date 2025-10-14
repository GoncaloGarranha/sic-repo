package sic.saga.demo.order.service;

import sic.saga.demo.order.model.OrderMessage;
import sic.saga.demo.order.model.SagaLog;
import sic.saga.demo.order.repository.SagaLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
//import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * This a simplified version of what an order service can be.
 * It must implement the SAGA pattern, in its orchestrated variation.
 * */
@Service
public class OrderService
{
    private Logger __logger = LoggerFactory.getLogger(getClass());

    public enum State {
        ERROR(0),
        STATE1(1);
        private int value;

        State(int val) {
            this.value = val;
        }

        public int getValue() {
            return value;
        }
    }; //TODO
    @Autowired
    private SagaLogRepository _repo;


    /**
     * TODO: This is where the Saga
     * */

    public void doSaga(OrderMessage order) {

        //TODO
        SagaLog s = init(order);
        nextState(s);
       }
    public void getSaga(String sagaIdr) {
    }

    @Transactional
    private SagaLog init(OrderMessage order)
    {
        //TODO
        UUID uuid = UUID.randomUUID();
        __logger.info(order.toString());

        //TODO
        SagaLog s = new SagaLog(uuid.toString(),State.ERROR.getValue(),order.toString());
        _repo.saveAndFlush(s);
        return s;
    }
    @Transactional
    private SagaLog nextState(SagaLog s)
    {
        //TODO
        s.setState(State.STATE1.getValue());
        _repo.saveAndFlush(s);
        return s;
    }
}
