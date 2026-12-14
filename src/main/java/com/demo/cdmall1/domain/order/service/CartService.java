package com.demo.cdmall1.domain.order.service;

import java.util.*;
import java.util.stream.*;

import jakarta.servlet.http.*;

import org.springframework.stereotype.Service;

import com.demo.cdmall1.domain.order.entity.Cart;
import com.demo.cdmall1.domain.product.entity.ProductFail;
import com.demo.cdmall1.domain.product.entity.ProductRepository;
import com.demo.cdmall1.util.ZmallUtil;

import lombok.*;

@RequiredArgsConstructor
@Service
public class CartService {
	private final ProductRepository dao;
	
	@SuppressWarnings("unchecked")
	private List<Cart> getCarts() {
		HttpSession session = ZmallUtil.getSession();
		if(session.getAttribute("carts")!=null) 
			return (List<Cart>)session.getAttribute("carts");
		return new ArrayList<>();
	}
	
	private void saveCarts(List<Cart> carts) {
		HttpSession session = ZmallUtil.getSession();
		session.setAttribute("carts", carts);
	}

	public void add(Cart cart) {
		List<Cart> carts = getCarts();
		for (Cart existing : carts) {
			if (Objects.equals(existing.getPno(), cart.getPno())) {
				Integer quantity = cart.getCount();
				if (quantity == null || quantity < 1) {
					throw new ProductFail.OutOfStockException();
				}
				long total = (long) existing.getCount() + quantity;
				requireStock(cart.getPno(), total);
				existing.setCount((int) total);
				existing.setCartPrice(existing.getCount() * existing.getPrice());
				saveCarts(carts);
				return;
			}
		}
		requireStock(cart.getPno(), cart.getCount() == null ? 0 : cart.getCount());
		carts.add(cart);
		saveCarts(carts);
	}

	public List<Cart> read() {
		return getCarts();
	}

	public List<Cart> increase(Integer pno) {
		List<Cart> carts = getCarts();
		for (Cart cart : carts) {
			if (Objects.equals(cart.getPno(), pno)) {
				increaseWithinStock(cart);
				break;
			}
		}
		saveCarts(carts);
		return carts;
	}

	private void increaseWithinStock(Cart cart) {
		requireStock(cart.getPno(), (long) cart.getCount() + 1);
		cart.increase();
	}

	private void requireStock(Integer pno, long requested) {
		if (pno == null || requested < 1) {
			throw new ProductFail.OutOfStockException();
		}
		Integer stock = dao.readStock(pno);
		if (stock == null || requested > stock) {
			throw new ProductFail.OutOfStockException();
		}
	}

	public List<Cart> decrease(Integer pno) {
		List<Cart> carts = getCarts();
		for(Cart cart:carts) {
			if(Objects.equals(cart.getPno(), pno))
				cart.decrease();
		}
		saveCarts(carts);
		return carts;
	}

	public List<Cart> delete(List<Integer> pnos) {
		List<Cart> carts = getCarts();
		List<Cart> newCarts = carts.stream().filter(cart->pnos.contains(cart.getPno())==false).collect(Collectors.toList());
		saveCarts(newCarts);
		return newCarts;
	}

	public String getUrl() {
		HttpSession session = ZmallUtil.getSession();
		
		return  ((String)session.getAttribute("saved_url"));
	}
}

