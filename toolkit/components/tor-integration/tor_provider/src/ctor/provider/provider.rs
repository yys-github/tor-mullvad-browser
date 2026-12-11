// Licensed under the Apache License, Version 2.0,
// <http://apache.org/licenses/LICENSE-2.0> or the MIT license
// <http://opensource.org/licenses/MIT>, at your option. This file may not be
// copied, modified, or distributed except according to those terms.

use std::{rc::Rc, sync::Arc};

use crate::ctor::{control_port::ControlPort, controller::*, gateway::*};

pub struct CtorProvider {
    controller: TorController<ControlPort>,
    gateway: Arc<dyn CTorGateway>,
}

impl CtorProvider {
    /// Create a new provider.
    /// The setup of the controller happens in a dedicated module, which then
    /// calls this constructor and passes over a ready to be used controller.
    pub(super) fn new(
        controller: TorController<ControlPort>,
        gateway: Arc<dyn CTorGateway>,
    ) -> Rc<Self> {
        Rc::new(Self {
            controller,
            gateway,
        })
    }
}
