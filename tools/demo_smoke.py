"""仅针对刚启动的本机演示库运行，会创建演示订单。"""
import requests


base = 'http://127.0.0.1:18081'
def call(path, token='', method='GET', **kw):
    r = requests.request(method, base + path, headers={'authorization':token}, timeout=12, **kw)
    r.raise_for_status()
    data = r.json()
    assert data['success'], (path, data.get('errorMsg'))
    return data.get('data')

def login(no):
    code = call('/user/code?studentNo=' + no, method='POST')
    return call('/user/login', method='POST', json={'studentNo':no, 'code':code})

assert 'app' in requests.get(base, timeout=8).text
goods = call('/goods/list?size=30')
photos = {item['images'] for item in goods}
assert len(goods) == 20 and photos == {f'/uploads/photo{i:02}.jpg' for i in range(1, 21)}
for path in photos:
    response = requests.get(base + path, timeout=8)
    response.raise_for_status()
    assert response.content.startswith(bytes.fromhex('ffd8')), path
print('20 product images OK')
seller = login('20210001')
buyer = login('20210002')
print('login OK')
order = call('/order/1', buyer, 'POST')
assert any(o['id'] == order and o['goodsTitle'] for o in call('/order/my?selling=true',seller))
call(f'/order/{order}/2',seller,'PUT')
call(f'/order/{order}/3',buyer,'PUT')
call(f'/review?orderId={order}&score=5&content=OK',buyer,'POST')
assert call('/message/list', seller)
print('ordinary trade + review + notifications OK')
hot = call('/order/seckill/4',buyer,'POST')
call(f'/order/{hot}/4',buyer,'PUT')
assert call('/goods/detail/4')['stock'] == 5
again = call('/order/seckill/4',buyer,'POST')
assert again != hot
call(f'/order/{again}/4',buyer,'PUT')
assert call('/goods/detail/4')['stock'] == 5
print('hot purchase + cancel + reorder OK')
