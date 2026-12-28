package com.filecombine.model;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeNode;
import java.util.Enumeration;

public class CheckBoxTreeNode extends DefaultMutableTreeNode {

    public CheckBoxTreeNode(FileNodeData data) {
        super(data);
    }

    public FileNodeData getData() {
        return (FileNodeData) getUserObject();
    }

    public CheckState getCheckState() {
        return getData().getCheckState();
    }

    public void setCheckState(CheckState state) {
        getData().setCheckState(state);
    }

    public void setCheckStateWithPropagation(CheckState state) {
        setCheckState(state);
        if (state != CheckState.INDETERMINATE) {
            propagateDown(this, state);
        }
        propagateUp(this.getParent());
    }

    private void propagateDown(CheckBoxTreeNode node, CheckState state) {
        Enumeration<TreeNode> children = node.children();
        while (children.hasMoreElements()) {
            CheckBoxTreeNode child = (CheckBoxTreeNode) children.nextElement();
            child.setCheckState(state);
            if (!child.isLeaf()) {
                propagateDown(child, state);
            }
        }
    }

    private void propagateUp(TreeNode parentNode) {
        if (!(parentNode instanceof CheckBoxTreeNode parent)) {
            return;
        }
        int checkedCount = 0;
        int uncheckedCount = 0;
        int childCount = parent.getChildCount();

        for (int i = 0; i < childCount; i++) {
            CheckBoxTreeNode child = (CheckBoxTreeNode) parent.getChildAt(i);
            CheckState childState = child.getCheckState();
            if (childState == CheckState.CHECKED) {
                checkedCount++;
            } else if (childState == CheckState.UNCHECKED) {
                uncheckedCount++;
            } else {
                // INDETERMINATE
                parent.setCheckState(CheckState.INDETERMINATE);
                propagateUp(parent.getParent());
                return;
            }
        }

        if (checkedCount == childCount && childCount > 0) {
            parent.setCheckState(CheckState.CHECKED);
        } else if (uncheckedCount == childCount) {
            parent.setCheckState(CheckState.UNCHECKED);
        } else {
            parent.setCheckState(CheckState.INDETERMINATE);
        }
        propagateUp(parent.getParent());
    }
}