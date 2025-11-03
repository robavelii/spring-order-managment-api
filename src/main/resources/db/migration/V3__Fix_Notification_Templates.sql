-- Update notification templates with corrected placeholder syntax
UPDATE notification_templates 
SET template = 'Dear {customerName},

Your order {orderNumber} has been successfully placed.

Order Total: ${totalAmount}

Thank you for your purchase!'
WHERE code = 'ORDER_PLACED';

UPDATE notification_templates 
SET template = 'Dear {customerName},

Your order {orderNumber} has been shipped.

Tracking Number: {trackingNumber}

Estimated Delivery: {estimatedDelivery}'
WHERE code = 'ORDER_SHIPPED';

UPDATE notification_templates 
SET template = 'Dear {customerName},

We were unable to process your payment for order {orderNumber}.

Please update your payment information.'
WHERE code = 'PAYMENT_FAILED';